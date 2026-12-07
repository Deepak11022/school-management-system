import { z } from 'zod';

/** Mirrors backend SubjectRequest validation rules. */
export const subjectSchema = z.object({
  subjectName: z
    .string()
    .trim()
    .min(1, 'Subject name is required')
    .max(100, 'Subject name must be at most 100 characters'),
  subjectCode: z.string().trim().max(30, 'Subject code must be at most 30 characters').optional(),
});

export type SubjectFormValues = z.infer<typeof subjectSchema>;
