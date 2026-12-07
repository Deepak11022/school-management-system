import { z } from 'zod';

/** Mirrors backend TeacherRequest validation rules. */
export const teacherSchema = z.object({
  employeeId: z
    .string()
    .trim()
    .min(1, 'Employee id is required')
    .max(50, 'Employee id must be at most 50 characters'),
  firstName: z
    .string()
    .trim()
    .min(1, 'First name is required')
    .max(100, 'First name must be at most 100 characters'),
  lastName: z.string().trim().max(100, 'Last name must be at most 100 characters').optional(),
  email: z.string().trim().max(150, 'Email must be at most 150 characters').optional(),
  phone: z.string().trim().max(15, 'Phone must be at most 15 characters').optional(),
  qualification: z.string().trim().max(150, 'Qualification must be at most 150 characters').optional(),
  joiningDate: z.string().trim().optional(),
  // Teacher login account fields (admin-created TEACHER accounts only).
  username: z.string().trim().max(100, 'Username must be at most 100 characters').optional(),
  userEmail: z.string().trim().max(150, 'User email must be at most 150 characters').optional(),
  password: z.string().max(100, 'Password must be at most 100 characters').optional(),
});

export type TeacherFormValues = z.infer<typeof teacherSchema>;
