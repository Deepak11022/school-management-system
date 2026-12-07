import { z } from 'zod';

const optionalText = (max: number) =>
  z
    .string()
    .max(max)
    .optional()
    .or(z.literal(''))
    .transform((v) => (v === '' ? undefined : v));

export const studentSchema = z.object({
  admissionNumber: z.string().trim().min(1, 'Admission number is required').max(50),
  rollNumber: z.string().trim().min(1, 'Roll number is required').max(50),
  firstName: z.string().trim().min(1, 'First name is required').max(100),
  lastName: optionalText(100),
  dateOfBirth: z.string().optional().or(z.literal('')),
  gender: optionalText(20),
  fatherName: z.string().trim().min(1, "Father's name is required").max(150),
  motherName: optionalText(150),
  admissionDate: z.string().optional().or(z.literal('')),
  phone: optionalText(15),
  email: z.string().trim().email('Enter a valid email').max(150).optional().or(z.literal('')),
  address: z.string().optional().or(z.literal('')),
  sectionId: z.number().int().positive().nullable().optional(),
  academicYearId: z.number({ required_error: 'Academic year is required', invalid_type_error: 'Academic year is required' }).int().positive(),
  guardianName: optionalText(150),
  guardianPhone: optionalText(15),
  userId: z.number().int().positive().nullable().optional(),
});

export type StudentFormValues = z.infer<typeof studentSchema>;
