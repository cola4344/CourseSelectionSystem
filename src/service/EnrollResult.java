package service;

public record EnrollResult(Status status, String message, String detail) {//这里的record相当于就是一个类，它的好处是省去了类如构造方法的等很多的代码，更加简洁
    public enum Status {//这里是内部枚举，之所以这样写是因为该枚举只对EnrollResult类起到作用，所以不必要再单独添加一个枚举
        /** 操作成功。 */
        SUCCESS,
        /** 课程编号不存在（含空输入）。 */
        COURSE_NOT_FOUND,
        /** 课程已满员。 */
        CAPACITY_FULL,
        /** 已经选过这门课。 */
        ALREADY_ENROLLED,
        /** 与已选课程时间冲突。 */
        TIME_CONFLICT,
        /** 退课时发现本人并没有选这门课。 */
        NOT_ENROLLED
    }
    public static EnrollResult success(String message, String detail) {
        return new EnrollResult(Status.SUCCESS, message, detail);
    }//这里限制了只能构造操作成功的对象
    public static EnrollResult failure(Status status, String message, String detail) {
        return new EnrollResult(status, message, detail);
    }//这里虽然第一个参数可以传入所有枚举，但是成功的构造方法不需要第一个参数，所以上面成功和失败的构造方法才分开
    public boolean isSuccess() {
        return this.status == Status.SUCCESS;//用当前对象的status进行判断，检验是不是SUCCESS
    }
}
