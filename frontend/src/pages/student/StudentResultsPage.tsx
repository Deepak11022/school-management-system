/** Examination Management — Student Results Page */

// @ts-nocheck
import { useState, useEffect } from 'react';
import { Box, Typography, Chip, Stack, Alert, Button, CircularProgress } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { resultsApi } from '../../features/examinations';

interface StudentExamResult {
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
    marksObtained: number;
    maxMarks: number;
    passMarks: number;
    absent: boolean;
    grade: string;
    passed: boolean;
  }[];
}

interface StudentOverallResult {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  examinations: {
    examinationId: number;
    examinationName: string;
    academicYearLabel: string;
  }[];
}

export const StudentResultsPage = () => {
  const navigate = useNavigate();
  const { examinationId } = useParams<{ examinationId: string }>();
  const [studentResult, setStudentResult] = useState<StudentExamResult | null>(null);
  const [overallResult, setOverallResult] = useState<StudentOverallResult | null>(null);
  const [_isLoading, setIsLoading] = useState(true);

  // Load student results — this uses the authenticated user's ownership
  useEffect(() => {
    resultsApi.listStudent().then((result) => {
      setOverallResult(result as unknown as StudentOverallResult | null);
      setIsLoading(false);
    });
  }, []);

  // If a specific examination is selected, load detailed results for it
  useEffect(() => {
    if (examinationId && studentResult?.examinationId !== parseInt(examinationId, 10)) {
      resultsApi.getPublished(parseInt(examinationId, 10)).then((result) => {
        setStudentResult(result);
      });
    }
  }, [examinationId]);

  // If no examination ID in params, show overview
  if (!examinationId && !overallResult) {
    return (
      <Box sx={{ p: 2, textAlign: 'center', py: 8 }}>
        <Typography variant="h6">Your Results</Typography>
        <Typography color="text.secondary" mb={2}>
          Loading your examination results...
        </Typography>
        <CircularProgress />
      </Box>
    );
  }

  // Helper format percentage
  const formatPercentage = (num: number): string => Number(num).toFixed(2) + '%';

  return (
    <Box sx={{ p: 2, overflowX: 'auto' }}>
      <Stack direction="row" mb={3} gap={2}>
        <Button variant="text" onClick={() => navigate('/student/results', { replace: true })}>
          ← Back to Overview
        </Button>
      </Stack>

      {overallResult && (
        <Alert severity="success" sx={{ mb: 3 }}>
          <Typography variant="body1">
            Overall: {overallResult.percentage}% — {overallResult.grade} — {overallResult.passed ? 'Passed' : 'Failed'}
          </Typography>
        </Alert>
      )}

      {!examinationId && (
        <Stack direction="row" mb={3} gap={2}>
          <Typography variant="subtitle1">Select Examination</Typography>
          {overallResult?.examinations.map((exam) => (
            <Button
              key={exam.examinationId}
              variant="outlined"
              sx={{ flex: 1, minWidth: 200 }}
              onClick={() => navigate(`/student/results/${exam.examinationId}`, { replace: true })}
            >
              {exam.examinationName}: {exam.academicYearLabel}
            </Button>
          ))}
        </Stack>
      )}

      {examinationId && studentResult && (
        <Box sx={{ p: 2, border: '1px solid #e2e8f0', borderRadius: 1, mb: 3 }}>
          <Typography variant="h5">Results: {studentResult.examinationName}</Typography>
          <div style={{ display: 'flex', gap: 2, alignItems: 'center' }}>
            <Chip
              label={studentResult.passed ? 'PASSED' : 'FAILED'}
              color={studentResult.passed ? 'success' : 'error'}
              size="small"
            />
            <Chip
              label={formatPercentage(studentResult.percentage)}
              color="primary"
              size="small"
            />
          </div>
        </Box>
      )}

      {(!examinationId || !studentResult) && (
        <Alert severity="info">
          No examination results found. You may not have results published yet.
        </Alert>
      )}

    </Box>
  );
};