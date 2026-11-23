package util;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Scanner;
public class ConsoleIO {
    public static final int EOF = Integer.MIN_VALUE;//这里的minvalue是-21亿，这里用来当结束标记，如果用-1当结束标记太过于常见，其他地方也可能出现
    private final Scanner scanner;
    public ConsoleIO(Scanner scanner) {
        this.scanner = Objects.requireNonNull(scanner, "scanner 不能为空");
    }//允许从外部直接注入scanner，方便测试
    public static ConsoleIO systemIn() {
        return new ConsoleIO(new Scanner(System.in, StandardCharsets.UTF_8));
    }//这里是直接从外部读入，用于平时的输入
    public String readLine(String prompt) {
        System.out.print(prompt);//打印出提示语
        System.out.flush();
        if (!scanner.hasNextLine()) {//判断用户输入是否为空
            return null;
        }
        String line = scanner.nextLine();//正式读取用户的输入
                return line == null ? null : line.trim();
    }
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readLine(prompt);
            if (line == null) {
                return EOF;//判断用户的输入已经结束
            }
            if (line.isEmpty()) {
                System.out.println("输入不能为空，请重新输入。");
                continue;
            }
            int value;
            try {
                value = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("输入无效（" + line + "），请输入 " + min + "-" + max + " 之间的整数。");
                continue;//如果输入的不是整数或者是其他的数据的话则显示输入无效
            }
            if (value < min || value > max) {
                System.out.println("输入超出范围，请输入 " + min + "-" + max + " 之间的整数。");
                continue;//如果输入的数超出了范围则显示输入超出范围
            }
            return value;
        }

    }
    public String readRequiredLine(String prompt) {//读入文本
        while (true) {
            String line = readLine(prompt);//提示词
            if (line == null) {
                return null;//判断是否为null
            }
            if (!line.isEmpty()) {//判断里面是否存入了字符
                return line;
            }
            System.out.println("输入不能为空，请重新输入。");
        }
    }
    public void println(String text) {
        System.out.println(text);
    }//输出一行文本
    public void println() {
        System.out.println();
    }//换行
    public boolean confirm(String prompt) {
        while (true) {
            String line = readLine(prompt);//得到用户的输入
            if (line == null) {
                return false;
            }
            String lower = line.toLowerCase();//都变为小写字母
            if (lower.equals("y") || lower.equals("yes") || lower.equals("是")) {
                return true;
            }
            if (lower.equals("n") || lower.equals("no") || lower.equals("否")) {
                return false;
            }
            System.out.println("请输入 y 或 n。");//只有在第一次输入错误时才会给用户提示
        }
    }
    public void close() {
        scanner.close();
    }
}
