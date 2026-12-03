package com.olp.service;

import com.olp.dto.*;
import com.olp.service.PerformanceReportRenderer.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PerformanceReportRendererTest {
    private final PerformanceReportRenderer renderer = new PerformanceReportRenderer();
    private final LocalDateTime time = LocalDateTime.of(2026, 1, 2, 10, 0);
    private PerformanceReportData data() {
        PerformanceReportData d = new PerformanceReportData();
        d.setCourseId(1); d.setCourseTitle("Networks");
        d.setGeneratedByName("Instructor"); d.setGeneratedAt(time);
        d.setAssessmentType("ALL"); return d;
    }
    private String csv(PerformanceReportData d) {
        return new String(renderer.renderCsv(d), StandardCharsets.UTF_8);
    }
    @Test void emptyReport() throws Exception {
        PerformanceReportData d = data();
        assertEquals(0,d.totalExportedRows());
        assertTrue(csv(d).startsWith("\uFEFFSECTION,KEY,VALUE"));
        assertTrue(csv(d).contains("All Time"));
        try(var pdf = Loader.loadPDF(renderer.renderPdf(d))) {
            assertEquals(1,pdf.getNumberOfPages());
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("No matching quiz or exam attempts"));
            assertTrue(text.contains("No student performance rows"));
        }
    }
    @Test void populatedReportAndPagination() throws Exception {
        PerformanceReportData d = data();
        d.setAssessmentId(7); d.setAssessmentType("QUIZ");
        d.setPublishedOnly(true); d.setStartDate(time); d.setEndDate(time.plusDays(1));
        d.setCompletionSummary(new CourseRosterSummaryResponse(1,"Networks",4,2,1,1,60,3));
        d.setAssessmentSummaries(List.of(new AssessmentSummaryRow("QUIZ",7,"Quiz " + "x".repeat(80),100,70,100,20,100,80)));
        List<StudentAttemptRow> rows = new ArrayList<>();
        for(int i=0;i<100;i++) rows.add(new StudentAttemptRow("QUIZ",7,"Quiz",i,"Student "+i,"student@example.test",1,70,100,70,i%2==0,"SUBMITTED",time));
        d.setStudentAttempts(rows);
        MissedTopicsAnalyticsResponse missed = new MissedTopicsAnalyticsResponse();
        MissedTopicMetricDto topic = new MissedTopicMetricDto(); topic.setTopic("Routing"); topic.setTotalAttempts(10); topic.setSeverity("HIGH");
        MissedQuestionMetricDto q = new MissedQuestionMetricDto(); q.setQuestionId(9); q.setTopic("Routing"); q.setQuestionText("Explain routing " + "x".repeat(90)); q.setPossiblyAmbiguous(true);
        MissedQuestionMetricDto q2 = new MissedQuestionMetricDto(); q2.setQuestionId(10); q2.setTopic("IP"); q2.setQuestionText("IP address");
        missed.setTopMissedTopics(List.of(topic)); missed.setTopMissedQuestions(List.of(q,q2)); d.setMissedTopics(missed);
        assertEquals(104,d.totalExportedRows());
        String csv = csv(d); assertTrue(csv.contains("MISSED_TOPICS,Routing")); assertTrue(csv.contains("MISSED_QUESTIONS,9")); assertTrue(csv.contains(",PASS,")); assertTrue(csv.contains(",FAIL,"));
        try(var pdf=Loader.loadPDF(renderer.renderPdf(d))) {
            assertTrue(pdf.getNumberOfPages()>1);
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("AMBIGUOUS")); assertTrue(text.contains("Student 99"));
        }
    }
    @Test void zeroEnrollmentAndOpenDateRanges() throws Exception {
        PerformanceReportData d = data(); d.setCompletionSummary(new CourseRosterSummaryResponse());
        d.setMissedTopics(new MissedTopicsAnalyticsResponse()); d.setStartDate(time);
        assertTrue(csv(d).contains("2026-01-02 to Present"));
        d.setStartDate(null); d.setEndDate(time); d.setGeneratedAt(null); d.setGeneratedByName(null); d.setCourseTitle("\u20b9 \u2014 \u2018a\u2019 \u201cB\u201d \u2013 \u03a9\n\t\r");
        assertTrue(csv(d).contains("Beginning to 2026-01-02"));
        try(var pdf=Loader.loadPDF(renderer.renderPdf(d))) { assertTrue(new PDFTextStripper().getText(pdf).contains("INR")); }
    }
    @Test void csvEscapesFormulaAndQuotedFields() {
        for(String prefix : List.of("=","+","-","@","\t","\r")) {
            PerformanceReportData d=data(); d.setCourseTitle(prefix+"value");
            assertTrue(csv(d).contains("'"+prefix+"value"));
        }
        PerformanceReportData d=data(); d.setCourseTitle("A,\"B\"\nC"); d.setGeneratedByName("");
        assertTrue(csv(d).contains("\"A,\"\"B\"\"\nC\""));
    }
}
