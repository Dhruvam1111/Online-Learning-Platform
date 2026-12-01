package com.olp.service;

import com.olp.entity.Course;
import com.olp.entity.Question;
import com.olp.entity.StudentSubtopicMastery;
import com.olp.entity.User;
import com.olp.repository.QuestionStatsRepository;
import com.olp.repository.QuestionSubtopicRepository;
import com.olp.repository.StudentSubtopicMasteryRepository;
import com.olp.repository.SubtopicRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * Contract skeleton for Elo mastery tracking, credit assignment, and HLR retention.
 * Implementation filled in parallel feature branch.
 */
@Service
public class MasteryService {

    private final StudentSubtopicMasteryRepository masteryRepository;
    private final QuestionStatsRepository questionStatsRepository;
    private final SubtopicRepository subtopicRepository;
    private final QuestionSubtopicRepository questionSubtopicRepository;

    public MasteryService(
            StudentSubtopicMasteryRepository masteryRepository,
            QuestionStatsRepository questionStatsRepository,
            SubtopicRepository subtopicRepository,
            QuestionSubtopicRepository questionSubtopicRepository) {
        this.masteryRepository = masteryRepository;
        this.questionStatsRepository = questionStatsRepository;
        this.subtopicRepository = subtopicRepository;
        this.questionSubtopicRepository = questionSubtopicRepository;
    }

    public void seedColdStartMastery(User student, Course course) {
        // Contract stub — implemented in Mastery & ML branch
    }

    public void recordOutcome(User student, Question question, BigDecimal outcomeFraction, Integer responseSeconds) {
        // Contract stub — implemented in Mastery & ML branch
    }

    public double computeRecallProbability(StudentSubtopicMastery mastery, LocalDateTime now) {
        return 1.0;
    }

    public List<StudentSubtopicMastery> getStudentMasteryForCourse(Integer studentId, Integer courseId) {
        if (studentId == null || courseId == null) {
            return Collections.emptyList();
        }
        return masteryRepository.findByStudentIdAndCourseId(studentId, courseId);
    }
}