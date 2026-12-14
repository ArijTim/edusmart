import {
  BarChart3, Bell, BookOpen, ClipboardCheck, Compass, FolderKanban, GraduationCap, LayoutDashboard, Library,
  Route, Settings, Sparkles, Tags, UserCircle, Users, type LucideIcon,
} from 'lucide-react'
import type { Role } from '@/types/api'

export interface NavItem { to: string; label: string; icon: LucideIcon; end?: boolean }
export interface NavSection { title: string; items: NavItem[] }

/** Role-specific navigation. Pure data so it can be unit-tested (navigation.test.ts). */
export const NAVIGATION: Record<Role, NavSection[]> = {
  STUDENT: [
    { title: 'Learn', items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, end: true },
      { to: '/courses', label: 'Course catalog', icon: Compass },
      { to: '/learn', label: 'My learning', icon: BookOpen, end: true },
      { to: '/learn/path', label: 'Learning path', icon: Route },
    ] },
    { title: 'Track', items: [
      { to: '/learn/progress', label: 'Progress & results', icon: BarChart3 },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'Profile', icon: UserCircle },
    ] },
  ],
  TEACHER: [
    { title: 'Teach', items: [
      { to: '/teacher', label: 'Dashboard', icon: LayoutDashboard, end: true },
      { to: '/teacher/courses', label: 'My courses', icon: Library },
      { to: '/teacher/ai-quiz', label: 'AI quiz generator', icon: Sparkles },
      { to: '/teacher/grading', label: 'Grading', icon: ClipboardCheck },
    ] },
    { title: 'Insight', items: [
      { to: '/teacher/analytics', label: 'Analytics', icon: BarChart3 },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'Profile', icon: UserCircle },
    ] },
  ],
  ADMIN: [
    { title: 'Platform', items: [
      { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
      { to: '/admin/users', label: 'Users', icon: Users },
      { to: '/admin/courses', label: 'Courses', icon: FolderKanban },
      { to: '/admin/categories', label: 'Categories', icon: Tags },
      { to: '/admin/enrollments', label: 'Enrollments', icon: GraduationCap },
    ] },
    { title: 'Operate', items: [
      { to: '/teacher/courses', label: 'Course editor', icon: Library },
      { to: '/admin/settings', label: 'Settings', icon: Settings },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'Profile', icon: UserCircle },
    ] },
  ],
}

export function navigationFor(role: Role): NavSection[] {
  return NAVIGATION[role]
}
