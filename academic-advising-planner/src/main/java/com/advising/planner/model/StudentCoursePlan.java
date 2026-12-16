package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Represents a single course entry in a student's multi-semester academic degree plan.
 */
@Entity
@Table(
        name = "student_course_plans",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_student_course_plan",
                columnNames = {"student_id", "course_id"}
        )
)
public class StudentCoursePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false)
    private Integer semesterNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlanCourseStatus status;

    @Column(nullable = true, length = 5)
    private String grade;

    @Column(name = "grade_verified", nullable = false)
    private boolean gradeVerified = false;

    public StudentCoursePlan() {
    }

    public StudentCoursePlan(User student, Course course, Integer semesterNumber, PlanCourseStatus status, String grade) {
        this.student = student;
        this.course = course;
        this.semesterNumber = semesterNumber;
        this.status = status;
        this.grade = grade;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }

    public PlanCourseStatus getStatus() {
        return status;
    }

    public void setStatus(PlanCourseStatus status) {
        this.status = status;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public boolean isGradeVerified() {
        return gradeVerified;
    }

    public void setGradeVerified(boolean gradeVerified) {
        this.gradeVerified = gradeVerified;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        StudentCoursePlan that = (StudentCoursePlan) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
