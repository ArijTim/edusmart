import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { api, errorMessage } from '@/lib/api'
import type { Category, CourseDetail, Enrollment, LearningPath, StudentQuiz } from '@/types/api'

export const get = <T,>(url: string, params?: object) => api.get<T>(url, { params }).then((r) => r.data)

export function useCategories() {
  return useQuery({ queryKey: ['categories'], queryFn: () => get<Category[]>('/categories'), staleTime: 300_000 })
}

export function useCourseDetail(courseId: number) {
  return useQuery({ queryKey: ['course', courseId], queryFn: () => get<CourseDetail>(`/courses/${courseId}`) })
}

export function useEnrollments(enabled = true) {
  return useQuery({ queryKey: ['enrollments'], queryFn: () => get<Enrollment[]>('/me/enrollments'), enabled })
}

export function useStudentQuizzes(courseId: number) {
  return useQuery({ queryKey: ['student-quizzes', courseId], queryFn: () => get<StudentQuiz[]>(`/courses/${courseId}/quizzes`) })
}

export function useLearningPath(courseId: number) {
  return useQuery({ queryKey: ['learning-path', courseId], queryFn: () => get<LearningPath>(`/me/courses/${courseId}/learning-path`) })
}

export function useEnroll() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (courseId: number) => api.post(`/courses/${courseId}/enroll`).then((r) => r.data),
    onSuccess: (_d, courseId) => {
      qc.invalidateQueries({ queryKey: ['enrollments'] })
      qc.invalidateQueries({ queryKey: ['course', courseId] })
      qc.invalidateQueries({ queryKey: ['notifications'] })
      toast.success('You are enrolled. Happy learning!')
    },
    onError: (e) => toast.error(errorMessage(e)),
  })
}
