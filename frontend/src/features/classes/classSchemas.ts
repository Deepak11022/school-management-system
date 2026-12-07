import { z } from 'zod';

/** Mirrors backend SchoolClassRequest. */
export const classSchema = z.object({
  className: z.string().trim().min(1, 'Class name is required').max(50, 'Class name must be at most 50 characters'),
});

export type ClassFormValues = z.infer<typeof classSchema>;
