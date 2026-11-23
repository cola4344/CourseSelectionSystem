package util;

public class TextAlign {
    private TextAlign() {// 工具类，禁止实例化
    }
    public static int displayWidth(String text) {//计算显示文本的长度
        if (text == null) {
            return 0;
        }
        int width = 0;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);//得到特殊符号比如中文对应的Unicode编码
            width += isWide(codePoint) ? 2 : 1;//如果得到的值为宽字符如中文等则加2，英文字符等则加1
            i += Character.charCount(codePoint);//计算有多少字符数
        }
        return width;
    }
    private static boolean isWide(int cp) {
        return (cp >= 0x1100 && cp <= 0x115F)        // 谚文字母
                || (cp >= 0x2E80 && cp <= 0x303E)    // CJK 部首、标点
                || (cp >= 0x3041 && cp <= 0x33FF)    // 假名、CJK 兼容
                || (cp >= 0x3400 && cp <= 0x4DBF)    // CJK 扩展 A
                || (cp >= 0x4E00 && cp <= 0x9FFF)    // CJK 基本区（绝大多数汉字）
                || (cp >= 0xA000 && cp <= 0xA4CF)    // 彝文
                || (cp >= 0xAC00 && cp <= 0xD7A3)    // 谚文音节
                || (cp >= 0xF900 && cp <= 0xFAFF)    // CJK 兼容汉字
                || (cp >= 0xFE30 && cp <= 0xFE6F)    // CJK 兼容形式
                || (cp >= 0xFF00 && cp <= 0xFF60)    // 全角字符
                || (cp >= 0xFFE0 && cp <= 0xFFE6)
                || (cp >= 0x1F300 && cp <= 0x1F64F)  // 常用 emoji
                || (cp >= 0x1F900 && cp <= 0x1F9FF)
                || (cp >= 0x20000 && cp <= 0x3FFFD); // CJK 扩展 B 及以后
    }//判断是否输入宽字符
    public static String padRight(String text, int width) {
        String value = text == null ? "" : text;
        int pad = width - displayWidth(value);
        return pad <= 0 ? value : value + " ".repeat(pad);
    }//在右侧添加空格使得左侧对齐
    public static String padLeft(String text, int width) {
        String value = text == null ? "" : text;
        int pad = width - displayWidth(value);
        return pad <= 0 ? value : " ".repeat(pad) + value;
    }//在左侧添加空格使得右侧对齐
}
