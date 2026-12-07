/** Examination Management — Student Report Cards Page */

// @ts-nocheck
import { useState, useEffect } from 'react';
import { Box, Typography, Stack, Alert, Button, CircularProgress } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { examinationReportsApi } from '../../features/examinations';
import { ReportCardResponse } from '../../features/examinations';

export interface ReportCardExamination {
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  subjects: {
    subjectId: number;
    subjectName: string;
    code: string;
    maxMarks: number;
    passMarks: number;
    marksObtained: number;
    absent: boolean;
    grade: string;
    passed: boolean;
  }[];
}

export const StudentReportCardsPage = () => {
  const navigate = useNavigate();
  const [reportCard, setReportCard] = useState<ReportCardResponse | null>(null);
  const [publishedReports, setPublishedReports] = useState<ReportCardResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const { studentId } = useParams<{ studentId: string }>();

  // Load the current authenticated student's report card
  useEffect(() => {
    (examinationReportsApi.getCurrentStudent as () => Promise<ReportCardResponse>)().then((card) => {
      setReportCard(card);
      setIsLoading(false);
    });
  }, []);

  // Load published reports
  useEffect(() => {
    (examinationReportsApi.listPublished as () => Promise<ReportCardResponse[]>)().then((reports) => {
      setPublishedReports(reports);
      setIsLoading(false);
    });
  }, []);

  if (!reportCard && !publishedReports) {
    return (
      <Box sx={{ p: 2, textAlign: 'center', py: 8 }}>
        <Typography variant="h6">Report Cards</Typography>
        <Typography color="text.secondary" mb={2}>
          Loading your report card...
        </Typography>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Box sx={{ p: 2, overflowX: 'auto' }}>
      <Stack direction="row" mb={3} gap={2}>
        <Button variant="text" onClick={() => navigate('/student/report-cards', { replace: true })}>
          ← Back
        </Button>
      </Stack>

      {/* --- Current Student's Report Card --- */}
      {reportCard && (
        <Box sx={{ p: 2, border: '1px solid #e2e8f0', borderRadius: 1, mb: 3 }}>
          <Typography variant="h5" sx={{ mb: 3 }}>
            Report Card — {reportCard.studentName} ({reportCard.admissionNumber})
          </Typography>

          <Stack direction="horizontal" spacing={2} sx={{ mb: 2 }} />
          <Typography variant="body1" sx={{ mb: 2 }}>
            Class: {reportCard.className} {reportCard.sectionName ? `Section ${reportCard.sectionName}` : ''}
          </Typography>
          <Typography variant="body1" sx={{ mb: 2 }}>
            Academic Year: {reportCard.academicYearLabel}
          </Typography>
          <Typography variant="body1" sx={{ mb: 2 }}>
            Overall Result: <b>{reportCard.grade}</b> — {Number(reportCard.percentage).toFixed(2)}% — {reportCard.passed ? 'Passed' : 'Failed'}
          </Typography>

          <Typography variant="h6" sx={{ mb: 3 }}>Examination Summary</Typography>

          {reportCard.examinations.map((exam) => (
            <Box key={exam.examinationId} sx={{ p: 1, border: '1px solid #e2e8f0', borderRadius: 0.5, mb: 1 }}>
              <Typography variant="subtitle1">{exam.examinationName}</Typography>
              <Stack direction="horizontal" spacing={1}>
                <Typography variant="body2">Obtained: {exam.totalMarksObtained}</Typography>
                <Typography variant="body2">Max: {exam.totalMaxMarks}</Typography>
                <Typography variant="body2" color={exam.passed ? 'green' : 'red'}>
                  {Number(exam.percentage).toFixed(2)}% — {exam.grade} — {exam.passed ? 'Passed' : 'Failed'}
                </Typography>
              </Stack>
            </Box>
          ))}
        </Box>
      )}

      {/* --- Published Reports List --- */}
      {publishedReports.length > 0 && (
        <Stack direction="row" mb={3} gap={2}>
          <Typography variant="subtitle1">Published Report Cards</Typography>
          {publishedReports.map((card) => (
            <Box key={card.studentId} sx={{ p: 1, border: '1px solid #e2e8f0', borderRadius: 0.5, mb: 1 }}>
              <Typography variant="subtitle1">{card.studentName} ({card.admissionNumber})</Typography>
              <Typography variant="body2">
                {card.academicYearLabel} — {Number(card.percentage).toFixed(2)}% — {card.grade} — {card.passed ? 'Passed' : 'Failed'}
              </Typography>
            </Box>
          ))}
        </Stack>
      )}

      {/* --- No reports found --- */}
      {!reportCard && publishedReports.length === 0 && (
        <Alert severity="info" sx={{ mb: 3 }}>
          No report cards found. Results may not be published yet.
        </Alert>
      )}

    </Box>
  );
};