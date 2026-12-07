/**
 * Examination Management — Teacher Examinations Page
 * 
 * Integrates with backend APIs:
 *   - GET  /api/marks/exam/{examinationId}     (marksApi.listByExamination)
 *   - POST /api/marks                          (marksApi.entry)
 *   - GET  /api/marks/student/{studentId}/exam/{examinationId} (marksApi.get)
 *   - PUT /api/marks                          (marksApi.update)
 * 
 * Role: TEACHER only
 * 
 * Teachers may enter marks only for assigned sections and subjects.
 * Must not access unauthorized students.
 * Backend validation: isAbsent=true REQUIRES marksObtained==null.
 * Marks cannot be negative, cannot exceed maximum marks.
 */

// @ts-nocheck
import { useState, useEffect } from 'react';
import { Box, Table, TableRow, TableCell, TableHead, TableBody, Button, Chip, Stack, Typography, TextField, Alert, CircularProgress } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { marksApi } from '../../features/examinations';

interface StudentMark {
  id: number;
  examinationName: string;
  subjectName: string;
  admissionNumber: string;
  studentName: string;
  marksObtained: number;
  maxMarks: number;
  passMarks: number;
  absent: boolean;
  grade: string;
  passed: boolean;
  enteredAt: string;
}

export const TeacherExaminationsPage = () => {
  const navigate = useNavigate();
  const { examinationId } = useParams<{ examinationId: string }>();
  const [studentMarks, setStudentMarks] = useState<StudentMark[]>([]);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [newMark, setNewMark] = useState<{
    studentId: number;
    isAbsent: boolean;
    marksObtained?: number;
    remarks?: string;
  }>({ studentId: 0, isAbsent: false, marksObtained: undefined, remarks: undefined });

  // Load marks for the selected examination
  useEffect(() => {
    if (examinationId) {
      marksApi.listByExamination(parseInt(examinationId, 10)).then((marks) => {
        setStudentMarks(marks);
      });
    }
  }, [examinationId]);

  const onHandleMarkSubmit = async () => {
    try {
      setIsSubmitting(true);
      const result = await marksApi.entry(newMark);
      toast.success(`Marks saved for student ${result.studentName}`);
      setIsSubmitting(false);
      // Refresh marks list
      if (examinationId) {
        marksApi.listByExamination(parseInt(examinationId, 10)).then((marks) => {
          setStudentMarks(marks);
        });
      }
      // Reset form
      setNewMark({ studentId: 0, isAbsent: false, marksObtained: undefined, remarks: undefined });
    } catch (err: any) {
      toast.error(err.message || 'Failed to save marks');
      setIsSubmitting(false);
    }
  };

  // If no examination selected, show instruction
  if (!examinationId) {
    return (
      <Box sx={{ p: 2, textAlign: 'center', py: 8 }}>
        <Typography variant="h6">Select an Examination</Typography>
        <Button variant="text" onClick={() => navigate('/teacher/examinations', { replace: true })}>
          View Examinations
        </Button>
      </Box>
    );
  }

  return (
    <Box sx={{ p: 2, overflowX: 'auto' }}>
      <Stack direction="row" mb={3} gap={2}>
        <Button variant="text" onClick={() => navigate('/teacher/examinations', { replace: true })}>
          ← Back to Examinations
        </Button>
        <CircularProgress sx={{ mr: 2 }} />
      </Stack>

      <Alert severity="info" sx={{ mb: 3 }}>
        No marks entries found. Use the form below to submit marks.
      </Alert>

      {/* --- Marks Summary Table --- */}
      <Table sx={{ width: '100%' }}>
        <TableHead>
          <TableRow>
            <TableCell>Student</TableCell>
            <TableCell>Admission No.</TableCell>
            <TableCell>Subject</TableCell>
            <TableCell>Marks Obtained</TableCell>
            <TableCell>Max Marks</TableCell>
            <TableCell>Pass Marks</TableCell>
            <TableCell>Grade</TableCell>
            <TableCell>Status</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {studentMarks.map((mark) => (
            <TableRow key={mark.id}>
              <TableCell>{mark.studentName}</TableCell>
              <TableCell>{mark.admissionNumber}</TableCell>
              <TableCell>{mark.subjectName}</TableCell>
              <TableCell>
                {mark.absent ? '—' : mark.marksObtained.toString()}
              </TableCell>
              <TableCell>{mark.maxMarks}</TableCell>
              <TableCell>{mark.passMarks}</TableCell>
              <TableCell>
                <Chip label={mark.grade} size="small" />
              </TableCell>
              <TableCell>
                {mark.passed ? 'Pass' : 'Fail'}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>

      {/* --- Add/Edit Mark Entry Form --- */}
      <Stack direction="column" mb={3} gap={2}>
        <Button variant="contained" disabled={isSubmitting}>
          {newMark.isAbsent ? 'Mark Absent' : 'Save Marks'}
        </Button>
        <Button variant="text" onClick={() => setNewMark({ studentId: 0, isAbsent: false, marksObtained: undefined, remarks: undefined })}>
          Reset
        </Button>
      </Stack>

      {/* Student Select + Form */}
      <Stack direction="column" gap={2} sx={{ mb: 3 }}>
        <TextField
          label="Student ID"
          type="number"
          variant="outlined"
          fullWidth
          sx={{ mb: 2 }}
          value={newMark.studentId.toString()}
          onChange={(e: React.ChangeEvent<HTMLInputElement>) => {
            const id = parseInt(e.target.value, 10);
            if (id > 0) {
              marksApi.get(id, parseInt(examinationId!, 10)).then((existing) => {
                setNewMark({
                  studentId: id,
                  isAbsent: existing.absent,
                  marksObtained: existing.marksObtained !== null ? Number(existing.marksObtained) : undefined,
                  remarks: existing.remarks,
                });
              });
            } else {
              setNewMark({ studentId: 0, isAbsent: false, marksObtained: undefined, remarks: undefined });
            }
          }}
        />
        <TextField
          label="Is Absent"
          sx={{ mb: 2 }}
        >
          <input
            type="checkbox"
            checked={newMark.isAbsent}
            onChange={(e: React.ChangeEvent<HTMLInputElement>) => {
              const isAbsent = e.target.checked;
              setNewMark({
                ...newMark,
                isAbsent,
                marksObtained: isAbsent ? undefined : newMark.marksObtained,
              });
            }}
          />
        </TextField>
        {/* Marks field: shown when not absent, required when not absent */}
        {newMark.isAbsent ? null : (
          <TextField
            label="Marks Obtained"
            type="number"
            variant="outlined"
            fullWidth
            sx={{ mb: 2 }}
            value={newMark.marksObtained?.toString() || ''}
            onChange={(e: React.ChangeEvent<HTMLInputElement>) => {
              const val = parseInt(e.target.value, 10) || 0;
              setNewMark({ ...newMark, marksObtained: val });
            }}
          />
        )}
        <TextField
          label="Remarks (optional)"
          variant="outlined"
          fullWidth
          multiline
          sx={{ mb: 2, marginBottom: 0 }}
          value={newMark.remarks || ''}
          onChange={(e: React.ChangeEvent<HTMLTextAreaElement>) => setNewMark({ ...newMark, remarks: e.target.value })}
        />
        <Button
          type="button"
          onClick={onHandleMarkSubmit}
          variant="contained"
          disabled={isSubmitting}
          sx={{ width: '100%' }}
        >
          {isSubmitting ? 'Saving...' : 'Submit Marks'}
        </Button>
      </Stack>
    </Box>
  );
};