package view;
import model.Course;
import model.Student;
import model.Weekday;
import service.EnrollResult;
import util.ConsoleIO;
import util.TextAlign;
import java.util.List;
public class ConsoleView {
    private static final int W_CODE = 8;
    private static final int W_NAME = 20;
    private static final int W_CREDIT = 6;
    private static final int W_TIME = 16;
    private static final int W_CAPACITY = 6;
    private static final int W_ENROLLED = 9;//规定每个要展示的部分的宽度
    private static final String SEPARATOR = "=".repeat(64);//生成64个等号的字符串
    private final ConsoleIO io;
    public ConsoleView(ConsoleIO io) {
        this.io = io;
    }

    public void printWelcome() {
        io.println(SEPARATOR);
        io.println("        学生选课系统");
        io.println(SEPARATOR);
    }//打印欢迎信息

    public void printWarnings(List<String> warnings) {
        for (String warning : warnings) {
            io.println("[提示] " + warning);
        }
        if (!warnings.isEmpty()) {
            io.println();
        }//隔行打印加载阶段的报错信息
    }

    public String promptStudentId() {
        return io.readLine("请输入学号（输入 0 退出）：");
    }//提示输入学号信息

    public void printInvalidStudent(String rawId) {
        io.println("学号 " + rawId + " 不存在，请重新输入（输入 0 退出）。");
        io.println();
    }//如果输入的学号不存在则返回对应信息

    public void printLoginSuccess(Student student) {
        io.println("登录成功，欢迎你，学号 " + student.id() + " 的同学。");
        io.println();
    }//登录成功的信息

    public void printMainMenu(Student student) {
        io.println("---------- 主菜单（学号 " + student.id() + "） ----------");
        io.println("1. 浏览课程");
        io.println("2. 选课");
        io.println("3. 退课");
        io.println("4. 查看个人课表");
        io.println("0. 退出系统");
        io.println(SEPARATOR);
    }//主菜单界面

    public void printCourseTable(List<Course> courses) {
        io.println(SEPARATOR);
        io.println(TextAlign.padRight("编号", W_CODE)
                + TextAlign.padRight("课程名称", W_NAME)
                + TextAlign.padLeft("学分", W_CREDIT)
                + "  " + TextAlign.padRight("上课时间", W_TIME)
                + TextAlign.padLeft("容量", W_CAPACITY)
                + TextAlign.padLeft("已选人数", W_ENROLLED));//这里把打印的信息进行了对齐处理，文本向左对齐，数字向右对齐，这里相当于表格的开头
        io.println("-".repeat(64));
        for (Course course : courses) {
            io.println(TextAlign.padRight(course.code(), W_CODE)
                    + TextAlign.padRight(course.name(), W_NAME)
                    + TextAlign.padLeft(course.creditText(), W_CREDIT)
                    + "  " + TextAlign.padRight(course.time().toString(), W_TIME)
                    + TextAlign.padLeft(String.valueOf(course.capacity()), W_CAPACITY)
                    + TextAlign.padLeft(String.valueOf(course.enrolled()), W_ENROLLED));
        }//将每个课程的信息进行打印
        io.println(SEPARATOR);
        io.println("共 " + courses.size() + " 门课程。");
        io.println();
    }

    public void printTimetable(Student student, List<Course> courses, String totalCredits) {
        io.println(SEPARATOR);
        io.println("              个人课表 · 学号 " + student.id());
        io.println(SEPARATOR);
        if (courses.isEmpty()) {
            io.println("本学期你还没有选择任何课程。");
            io.println(SEPARATOR);
            io.println();
            return;
        }
        for (Weekday day : Weekday.values()) {//这里的value方法得到含有weekday枚举的数组
            boolean printedHeader = false;
            for (Course course : courses) {
                if (course.time().day() != day) {
                    continue;//如果这节课不是该天的课就跳过打印
                }
                if (!printedHeader) {
                    io.println("[" + day.label() + "]");//打印日期
                    printedHeader = true;
                }//这里保证了日期只会打印一次
                io.println("  " + TextAlign.padRight(course.code(), W_CODE)
                        + TextAlign.padRight(course.name(), W_NAME)
                        + TextAlign.padRight(course.time().toString(), W_TIME)
                        + course.creditText() + " 学分");//展示课程信息
            }
        }
            io.println("-".repeat(64));
            io.println("共 " + courses.size() + " 门课程，合计 " + totalCredits + " 学分。");
            io.println(SEPARATOR);
            io.println();

    }
    public void printResult(EnrollResult result) {
        if (result.isSuccess()) {
            io.println("[成功] " + result.message());
        } else {
            io.println("[失败] " + result.message());
        }
        io.println();
    }//打印选课成功和失败的信息
    public void printSaveFailure(String detail) {
        io.println("[警告] 保存数据失败：" + detail);
    }//打印保存失败的提示
    public void printGoodbye() {
        io.println("数据已保存，感谢使用，再见！");
    }//退出的提示
}