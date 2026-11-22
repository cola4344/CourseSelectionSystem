package service;
import model.ClassTime;
import model.Course;
import model.Student;
import model.Weekday;
import store.CourseCatalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
public class EnrollmentService {
    private final CourseCatalog courseCatalog;

    public EnrollmentService(CourseCatalog courseCatalog) {
        this.courseCatalog = courseCatalog;
    }//创建对象，里面存放了课程的存储信息

    public EnrollResult enroll(Student student, String rawCode) {
        String canonical;
        try {
            canonical = Course.canonicalCode(rawCode);//将所有课程代码统一格式，并判断传入的代码是否为空
        } catch (IllegalArgumentException e) {
            return EnrollResult.failure(EnrollResult.Status.COURSE_NOT_FOUND,
                    "课程编号不能为空，请重新输入。", "");
        }
        Course course = courseCatalog.find(canonical);
        if (course == null) {
            return EnrollResult.failure(EnrollResult.Status.COURSE_NOT_FOUND,
                    "课程编号 " + canonical + " 不存在，请检查后重试。", canonical);
        }//查找传入的代码是否有对应的课程
        if (course.isFull()) {
            return EnrollResult.failure(EnrollResult.Status.CAPACITY_FULL,
                    "课程 " + course.code() + " " + course.name()
                            + " 已满（" + course.enrolled() + "/" + course.capacity() + "），无法选课。",
                    course.code());
        }//判断人数是否超过了课程最大容量，若超过则返回含有错误信息的构造对象
        if (student.has(course.code())) {
            return EnrollResult.failure(EnrollResult.Status.ALREADY_ENROLLED,
                    "你已经选过课程 " + course.code() + " " + course.name() + "，无需重复选课。",
                    course.code());
        }//判断是否选过了这门课
        Course conflict = findConflict(student, course);
        if (conflict != null) {
            return EnrollResult.failure(EnrollResult.Status.TIME_CONFLICT,
                    "时间冲突：课程 " + course.code() + " " + course.name()
                            + "（" + course.time() + "）与已选课程 "
                            + conflict.code() + " " + conflict.name()
                            + "（" + conflict.time() + "）重叠。",
                    conflict.code());
        }//是否与其他选课时间发生冲突
        course.enrollOne();
        student.addCourse(course.code());
        return EnrollResult.success(
                "选课成功：" + course.code() + " " + course.name() + "，当前已选 "
                        + course.enrolled() + "/" + course.capacity() + " 人。",
                course.code());
    }//只有满足了上述所有条件才会创建成功的对象
    public EnrollResult drop(Student student, String rawCode) {
        String canonical;
        try {
            canonical = Course.canonicalCode(rawCode);
        } catch (IllegalArgumentException e) {
            return EnrollResult.failure(EnrollResult.Status.COURSE_NOT_FOUND,
                    "课程编号不能为空，请重新输入。", "");
        }//检查传入的编号
        Course course = courseCatalog.find(canonical);
        if (course == null) {
            return EnrollResult.failure(EnrollResult.Status.COURSE_NOT_FOUND,
                    "课程编号 " + canonical + " 不存在，请检查后重试。", canonical);
        }
        if (!student.has(course.code())) {
            return EnrollResult.failure(EnrollResult.Status.NOT_ENROLLED,
                    "你没有选过课程 " + course.code() + " " + course.name() + "，无法退课。",
                    course.code());
        }//如果发现没有选过该课程则返回错误的对象
        course.dropOne();//退掉课程
        student.removeCourse(course.code());
        return EnrollResult.success(
                "退课成功：" + course.code() + " " + course.name() + "，当前已选 "
                        + course.enrolled() + "/" + course.capacity() + " 人。",
                course.code());
    }//返回退课成功的信息
    public Course findConflict(Student student, Course target) {
        ClassTime targetTime = target.time();//得到需要判断的课程
        for (Course chosen : enrolledCourses(student)) {
            if (chosen.code().equals(target.code())) {
                continue;//如果是同一门课程则跳过该轮循环
            }
            if (chosen.time().overlaps(targetTime)) {
                return chosen;//如果这两个课程的时间存在重叠则返回重叠课程的信息
            }
        }
        return null;//如果没有重叠课程则返回null
        }
    public List<Course> enrolledCourses(Student student) {
        List<Course> result = new ArrayList<>();
        for (String code : student.courseCodes()) {
            Course course = courseCatalog.find(code);
            if (course != null) {
                result.add(course);//将课程代码存放进集合中
            }
        }
        result.sort(Comparator.comparingInt((Course c) -> c.time().day().ordinal())//先比课程对应是星期几以此升序
                .thenComparingInt(c -> c.time().startPeriod()));//如果星期几相同则通过课程的时间来升序
        return result;
    }
    public List<Course> coursesOn(List<Course> courses, Weekday day) {
        List<Course> result = new ArrayList<>();
        for (Course course : courses) {//将集合里面每个course对象拿出来
            if (course.time().day() == day) {
                result.add(course);//得到指定日期的课程表，如果day==1，则返回周一的课程表
            }
        }
        return result;
    }
    public String totalCreditsText(Student student) {
        int tenths = 0;
        for (Course course : enrolledCourses(student)) {
            tenths += course.creditTenths();
        }
        return String.format(Locale.ROOT, "%.1f", tenths / 10.0);//计算一共选的课的学分的的总和
    }
    }
}
