package store;
import model.ClassTime;
import model.Course;
import model.Student;
import model.Weekday;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;public class DataStore {
    /*
     * 数据存取层：负责 courses.txt / students.txt 的读与写。
     *
     * 为什么要有这一层
     * 题面对持久化的要求很具体（文件不存在用预置数据、按固定格式保存、重启后一致），
     * 但这些细节和"学生怎么选课"完全无关。把它们关在一个类里，
     * Main 只需要说"加载"和"保存"，不需要知道文件长什么样。
     *
     * 文件格式
     * courses.txt  每行：编号,名称,学分,星期,开始节,结束节,容量,已选人数
     *              例如：C001,高等数学A,4.0,1,1,2,60,3
     * students.txt 每行：学号,课程编号1,课程编号2,...
     *              例如：2024001,C001,C004,C011
     *              没选课时只写学号：2024002
     *
     * 用英文逗号分隔、每行一条记录，是为了"人能直接打开看、也能手工改"。
     * 星期存 1-7 而不是"周一"，是因为机器解析整数比解析中文更不容易出错。
     *
     * 坏数据的处理原则
     *   - OS 层面的读写失败（权限、磁盘）→ 抛 IOException，由上层决定提示并退出；
     *   - 内容层面的个别坏行 → 跳过该行 + 记一条警告，不让整个程序崩掉；
     *   - 整个文件都不可用 → 回退到预置数据，并明确告诉用户"已使用预置数据"。
     */
    public static final String COURSE_FILE = "courses.txt";//课程文件
    public static final String STUDENT_FILE = "students.txt";//学生文件
    private static final int COURSE_FIELD_COUNT = 8;//每条课程记录的数字段
    private final Path dir;

    public DataStore(Path dir) {
        this.dir = dir;
    }//可以传入临时数据进行测试，防止污染真实数据

    public record LoadOutcome(CourseCatalog catalog, StudentRoster roster, List<String> warnings) {
    }//加载的结果，无论打印加载成功或者加载失败的原因

    public Path courseFile() {
        return dir.resolve(COURSE_FILE);//与dir结合返回相对路径
    }//传入课程的真实路径

    public Path studentFile() {
        return dir.resolve(STUDENT_FILE);
    }//传入学生的真实路径

    public LoadOutcome load() throws IOException {
        List<String> warnings = new ArrayList<>();
        CourseCatalog catalog = loadCourses(warnings);
        StudentRoster roster = loadStudents(warnings);
        reconcile(catalog, roster, warnings);//该方法用来校验学生信息和选课信息是否一致
        return new LoadOutcome(catalog, roster, warnings);//显示加载结果，如果出现异常则返回异常结果，如果没有则返回加载结果对象
    }

    private CourseCatalog loadCourses(List<String> warnings) throws IOException {
        Path file = courseFile();
        if (!Files.exists(file)) {
            warnings.add("未找到 " + COURSE_FILE + "，已使用预置的 20 门课程。");
            return CourseCatalog.preset();
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);//将file中的数据以行为单位存入集合中
        CourseCatalog catalog = new CourseCatalog();
        int lineNo = 0;//用来分析报错时哪一行数据有问题
        int badLines = 0;//用来反应哪行出现了问题
        for (String raw : lines) {
            lineNo++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {//#在文本中起到了注释的作用，所以掠过
                continue;
            }
            try {
                Course course = parseCourseLine(line);
                catalog.add(course);//将课程放入储存课程的集合中
            } catch (RuntimeException e) {
                badLines++;
                warnings.add(COURSE_FILE + " 第 " + lineNo + " 行无法解析，已跳过（" + e.getMessage() + "）");//提示出现了报错的位置
            }
        }
        if (catalog.size() == 0) {
            warnings.add(COURSE_FILE + " 中没有可用课程，已回退到预置的 20 门课程。");
            return CourseCatalog.preset();//如果catalog中没有储存的话
        }
        if (badLines > 0) {
            warnings.add(COURSE_FILE + " 共跳过 " + badLines + " 行无效记录。");
        }//返回有多少条报错信息
        return catalog;//返回存放好数据的集合
    }

    private static Course parseCourseLine(String line) {
        String[] parts = line.split(",", -1);//这里的作用是将line中以，为分割进入数组，-1参数的意义是保留末尾有空格
        if (parts.length != COURSE_FIELD_COUNT) {//要求课程信息的字段
            throw new IllegalArgumentException("应有 " + COURSE_FIELD_COUNT + " 个字段，实际 " + parts.length + " 个");
        }
        String code = parts[0].trim();//得到了课程代码
        String name = parts[1].trim();//得到了课程名字
        int creditTenths = creditsToTenths(parts[2].trim());//得到该课程的学分
        Weekday day = Weekday.ofIso(Integer.parseInt(parts[3].trim()));//得到该课程的日期
        int start = Integer.parseInt(parts[4].trim());//起始时间
        int end = Integer.parseInt(parts[5].trim());//结束时间
        int capacity = Integer.parseInt(parts[6].trim());//最大容量
        int enrolled = Integer.parseInt(parts[7].trim());//返回注册情况
        return new Course(code, name, creditTenths, ClassTime.of(day, start, end), capacity, enrolled);
    }

    private static int creditsToTenths(String text) {
        try {
            return (int) Math.round(Double.parseDouble(text) * 10);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("学分不是合法数字：" + text);
        }
    }//将传入的字符串的数据转换为十分制学分

    private StudentRoster loadStudents(List<String> warnings) throws IOException {
        StudentRoster roster = StudentRoster.preset();
        Path file = studentFile();
        if (!Files.exists(file)) {
            warnings.add("未找到 " + STUDENT_FILE + "，已使用预置的 50 名学生（均未选课）。");
            return roster;
        }//读入学生对象，如果读入失败则加载预留好的学生集合
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);//用集合存入每个学生的信息
        int lineNo = 0;//记录哪个学生数据有问题
        int unknownStudents = 0;//记录第第几个学生的学号有问题
        for (String raw : lines) {
            lineNo++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(",", -1);
            String id = parts[0].trim();
            Student student = roster.find(id);//查找是否有对应的学生
            if (student == null) {
                unknownStudents++;
                warnings.add(STUDENT_FILE + " 第 " + lineNo + " 行的学号 " + id + " 不在名单中，已跳过。");
                continue;
            }
            for (int i = 1; i < parts.length; i++) {//该方法输出的是课程，而0索引对应的是学号
                String code = parts[i].trim();
                if (code.isEmpty()) {
                    continue;
                }
                student.addCourse(Course.canonicalCode(code));//将课程传入学生对象中
            }
        }
        if (unknownStudents > 0) {
            warnings.add(STUDENT_FILE + " 共跳过 " + unknownStudents + " 条未知学号的记录。");
        }
        return roster;//返回装满了学生的集合
    }

    private void reconcile(CourseCatalog catalog, StudentRoster roster, List<String> warnings) {// 1. 清除指向不存在课程的选课记录
        int danglingCodes = 0;//记录有几条不存在课程的选课
        for (Student student : roster.all()) {
            List<String> codes = new ArrayList<>(student.courseCodes());
            for (String code : codes) {
                if (catalog.find(code) == null) {
                    student.removeCourse(code);//将该课程从学生选课中去除
                    danglingCodes++;
                }
            }
        }
        if (danglingCodes > 0) {
            warnings.add("已清理 " + danglingCodes + " 条指向不存在课程的选课记录。");
        }
        int recalculated = 0;
        for (Course course : catalog.all()) {
            List<Student> holders = new ArrayList<>();//该集合只存放小于报名的最大课程容量的学生
            for (Student student : roster.all()) {
                if (student.has(course.code())) {
                    holders.add(student);
                }
            }
            if (holders.size() > course.capacity()) {
                int overflow = holders.size() - course.capacity();
                for (int i = holders.size() - 1; i >= course.capacity(); i--) {
                    holders.get(i).removeCourse(course.code());
                }//如果人数过多则会退课
                warnings.add("课程 " + course.code() + " 的选课人数超过容量，已强制退掉 " + overflow + " 人。");
            }
            int actual = Math.min(holders.size(), course.capacity());//得到实际的人数
            if (course.enrolled() != actual) {
                recalculated++;//统计有多少门课程有问题
            }//判断实际数据和读入的数据是否一直
            course.syncEnrolled(actual);
        }
        if (recalculated > 0) {
            warnings.add("已根据学生选课记录重算 " + recalculated + " 门课程的已选人数。");
        }//返回错误课程信息
        }
    public void save(CourseCatalog catalog, StudentRoster roster) throws IOException {
        Files.createDirectories(dir);//检查dir路径是否存在
        writeAtomically(courseFile(), renderCourses(catalog));//将catalog对象转换成字符串存入第一个参数传入的路径中
        writeAtomically(studentFile(), renderStudents(roster));//将roster对象转换成字符串存入学生文件的路径中
    }
    String renderCourses(CourseCatalog catalog) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 课程编号,课程名称,学分,星期(1-7),开始节,结束节,容量,已选人数\n");
        for (Course course : catalog.all()) {
            sb.append(course.code()).append(',')
                    .append(course.name()).append(',')
                    .append(course.creditText()).append(',')
                    .append(course.time().day().isoValue()).append(',')
                    .append(course.time().startPeriod()).append(',')
                    .append(course.time().endPeriod()).append(',')
                    .append(course.capacity()).append(',')
                    .append(course.enrolled()).append('\n');
        }
        return sb.toString();//读取course中的信息，把该信息转换为字符串
    }
    String renderStudents(StudentRoster roster) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 学号,课程编号1,课程编号2,...\n");
        for (Student student : roster.all()) {
            sb.append(student.id());
            for (String code : student.courseCodes()) {
                sb.append(',').append(code);
            }
            sb.append('\n');
        }
        return sb.toString();//将学生的信息传入并转化为字符串
    }
    private static void writeAtomically(Path target, String content) throws IOException {
        Path parent = target.toAbsolutePath().getParent();//得到储存数据的路径
        Path temp = Files.createTempFile(parent, target.getFileName().toString(), ".tmp");//做备份处理
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);//将备份的数据写入字符串
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);//保证了数据的完整性，要么一次全部输入，要么全部输入失败
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);//如果temp存在就删除
        }
    }
    }

