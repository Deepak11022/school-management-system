import { z } from 'zod';

/** Mirrors backend SectionRequest validation rules. */
export const sectionSchema = z.object({
  classId: z.number().int().positive({ message: 'Class is required' }),
  sectionName: z
    .string()
    .trim()
    .min(1, 'Section name is required')
    .max(20, 'Section name must be at most 20 characters'),
});

export type SectionFormValues = z.infer<typeof sectionSchema>;
