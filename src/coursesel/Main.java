package coursesel;
import java.io.IOException;
import java.nio.file.Path;
public class Main {/*
 * 程序入口
 * main 里只有"启动"这一件事：创建应用、运行、处理无法恢复的启动错误。
 * 所有流程都在 App 里，所有规则在各层类里。
 * 保持 main 短小，是避免"面条代码"的第一道防线——
 * 一旦 main 开始出现 if/for 和业务判断，就说明该往上层类里挪了。
 */
    public static void main(String[] args) {
        try {
            new App(Path.of(".")).run();
        } catch (IOException e) {
            System.err.println("启动失败：无法读取数据文件 —— " + e.getMessage());//方便排查错误
            System.err.println("请检查程序所在目录下 courses.txt / students.txt 的读取权限。");
            System.exit(1);
        }
    }
}//main方法只做关于程序启动的工作
