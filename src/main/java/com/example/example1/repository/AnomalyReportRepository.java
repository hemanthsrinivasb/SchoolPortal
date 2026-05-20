package com.example.example1.repository;

import com.example.example1.model.AnomalyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnomalyReportRepository extends JpaRepository<AnomalyReport, Long> {

    List<AnomalyReport> findByResolvedFalseOrderByCreatedAtDesc();

    List<AnomalyReport> findBySeverityAndResolvedFalse(AnomalyReport.Severity severity);

    List<AnomalyReport> findByAnomalyTypeAndResolvedFalse(AnomalyReport.AnomalyType anomalyType);
}
