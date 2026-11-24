package coursesel;
import model.Course;
import model.Student;
import service.EnrollResult;
import service.EnrollmentService;
import store.CourseCatalog;
import store.DataStore;
import store.StudentRoster;
import util.ConsoleIO;
import view.ConsoleView;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
public class App {
    private static final int EXIT_MENU = 0;
    private static final int MENU_MIN = 0;
    private static final int MENU_MAX = 4;

    private final ConsoleIO io;
    private final ConsoleView view;
    private final DataStore store;
    private final CourseCatalog catalog;
    private final StudentRoster roster;
    private final EnrollmentService service;

    public App(Path dataDir) throws IOException {
        this.io = ConsoleIO.systemIn();
        this.view = new ConsoleView(io);
        this.store = new DataStore(dataDir);
        DataStore.LoadOutcome loaded = store.load();
        this.catalog = loaded.catalog();
        this.roster = loaded.roster();
        this.service = new EnrollmentService(catalog);
        this.view.printWelcome();
        this.view.printWarnings(loaded.warnings());
    }//创建程序运行对象，数据由外部传入，方便后续的测试

    public void run() {
        Student student = login();
        if (student == null) {
            io.close();
            return;
        }
        view.printLoginSuccess(student);//学生登录程序，打印登陆成功的信息
        boolean running = true;
        while (running) {
            view.printMainMenu(student);//打印主菜单界面
            int choice = io.readInt("请选择操作：", MENU_MIN, MENU_MAX);//选择的操作
            if (choice == ConsoleIO.EOF || choice == EXIT_MENU) {
                running = false;
                continue;//结束程序的运行
            }
            switch (choice) {
                case 1 -> browseCourses();//浏览课程
                case 2 -> enrollCourse(student);//选课界面
                case 3 -> dropCourse(student);//退课
                case 4 -> showTimetable(student);//课程表
                default -> io.println("未知操作。");//如果输入了其他数据则返回这个
            }
        }
        saveAndExit();
        io.close();
    }
    private Student login() {
        while (true) {
            String rawId = view.promptStudentId();//提示输入学号
            if (rawId == null) {
                return null;
            }
            if (rawId.isEmpty()) {
                io.println("学号不能为空，请重新输入（输入 0 退出）。");
                io.println();
                continue;
            }
            if (rawId.equals("0")) {
                return null;
            }
            Student student = roster.find(rawId);//查找对应的学生
            if (student == null) {
                view.printInvalidStudent(rawId);
                continue;
            }
            return student;//返回对应的学生的信息
        }
    }
    private void browseCourses() {
        view.printCourseTable(catalog.browseOrder());//展示所有的课程信息
    }
    private void enrollCourse(Student student) {
        String code = io.readRequiredLine("请输入要选的课程编号（输入 0 返回主菜单）：");
        if (code == null) {
            return;
        }
        if (code.equals("0")) {
            return;
        }
        EnrollResult result = service.enroll(student, code);//将对应的课程添加到学生对象中
        view.printResult(result);//返回选课成功的信息
    }
    private void dropCourse(Student student) {
        String code = io.readRequiredLine("请输入要退的课程编号（输入 0 返回主菜单）：");
        if (code == null) {
            return;
        }
        if (code.equals("0")) {
            return;
        }
        EnrollResult result = service.drop(student, code);
        view.printResult(result);//返回学生退课成功的信息
    }
    private void showTimetable(Student student) {
        List<Course> courses = service.enrolledCourses(student);//将学生对象的课程提取进入一个集合
        view.printTimetable(student, courses, service.totalCreditsText(student));//打印课程表信息
    }
    private void saveAndExit() {
        try {
            store.save(catalog, roster);//保存学生名单和课程表
            view.printGoodbye();//打印退出信息
        } catch (IOException e) {
            view.printSaveFailure(e.getMessage());//打印报错信息方便排查错误
        }
    }
}
