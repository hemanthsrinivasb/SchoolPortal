package com.example.example1.service;

import com.example.example1.event.CampusEventProducer;
import com.example.example1.model.Assignment;
import com.example.example1.model.AssignmentSubmission;
import com.example.example1.model.Course;
import com.example.example1.model.Person;
import com.example.example1.repository.AssignmentRepository;
import com.example.example1.repository.AssignmentSubmissionRepository;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final PersonRepository personRepository;
    private final CoursesRepository coursesRepository;
    private final CampusEventProducer eventProducer;

    public Assignment createAssignment(Integer courseId, String title, String description,
                                       LocalDateTime dueDate, Integer maxScore) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        Assignment a = new Assignment();
        a.setCourse(course);
        a.setTitle(title);
        a.setDescription(description);
        a.setDueDate(dueDate);
        a.setMaxScore(maxScore);
        a.setStatus(Assignment.AssignmentStatus.DRAFT);
        return assignmentRepository.save(a);
    }

    public Assignment updateStatus(Long assignmentId, Assignment.AssignmentStatus status) {
        Assignment a = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + assignmentId));
        a.setStatus(status);
        return assignmentRepository.save(a);
    }

    public List<Assignment> getAssignmentsForCourse(Integer courseId) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        return assignmentRepository.findByCourse(course);
    }

    public AssignmentSubmission submit(Long assignmentId, Integer studentId, String content) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + assignmentId));
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));

        AssignmentSubmission sub = submissionRepository
                .findByStudentAndAssignment(student, assignment)
                .orElse(new AssignmentSubmission());
        sub.setAssignment(assignment);
        sub.setStudent(student);
        sub.setContent(content);
        sub.setSubmittedAt(LocalDateTime.now());
        sub.setStatus(AssignmentSubmission.SubmissionStatus.PENDING);
        AssignmentSubmission saved = submissionRepository.save(sub);
        eventProducer.sendEvent("ASSIGNMENT_SUBMITTED", saved.getId(), student.getEmail(),
                assignment.getTitle());
        return saved;
    }

    public AssignmentSubmission gradeSubmission(Long submissionId, Integer score, String feedback) {
        AssignmentSubmission sub = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + submissionId));
        sub.setScore(score);
        sub.setFeedback(feedback);
        sub.setStatus(AssignmentSubmission.SubmissionStatus.GRADED);
        return submissionRepository.save(sub);
    }

    public List<AssignmentSubmission> getSubmissionsForAssignment(Long assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + assignmentId));
        return submissionRepository.findByAssignmentOrderBySubmittedAtAsc(assignment);
    }

    public List<AssignmentSubmission> getSubmissionsForStudent(Integer studentId) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        return submissionRepository.findByStudentOrderBySubmittedAtDesc(student);
    }
}
