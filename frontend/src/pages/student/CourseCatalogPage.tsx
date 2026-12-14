import { useQuery, keepPreviousData } from '@tanstack/react-query'
import { Search, SearchX } from 'lucide-react'
import { useEffect, useState } from 'react'
import { CourseCardView } from '@/components/CourseCardView'
import { Button } from '@/components/ui/button'
import { EmptyState, ErrorState, Skeleton } from '@/components/ui/feedback'
import { Input, Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { get, useCategories } from '@/hooks/queries'
import type { CourseCard, Page } from '@/types/api'

export default function CourseCatalogPage() {
  const [q, setQ] = useState('')
  const [debounced, setDebounced] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [difficulty, setDifficulty] = useState('')
  const [sort, setSort] = useState('newest')
  const [page, setPage] = useState(0)
  const categories = useCategories()

  useEffect(() => {
    const t = setTimeout(() => { setDebounced(q.trim()); setPage(0) }, 300)
    return () => clearTimeout(t)
  }, [q])

  const filters = { q: debounced || undefined, categoryId: categoryId || undefined, difficulty: difficulty || undefined, sort, page, size: 9 }
  const courses = useQuery({
    queryKey: ['courses', filters],
    queryFn: () => get<Page<CourseCard>>('/courses', filters),
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <PageHeader eyebrow="Catalog" title="Explore courses" description="Published courses from EduSmart teachers. Each lesson is mapped to learning objectives." />
      <div className="mb-6 grid gap-3 md:grid-cols-[1fr_auto_auto_auto]">
        <label className="relative">
          <span className="sr-only">Search courses</span>
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted" />
          <Input className="pl-9" placeholder="Search by title or summary…" value={q} onChange={(e) => setQ(e.target.value)} />
        </label>
        <Select aria-label="Category" value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPage(0) }}>
          <option value="">All categories</option>
          {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </Select>
        <Select aria-label="Level" value={difficulty} onChange={(e) => { setDifficulty(e.target.value); setPage(0) }}>
          <option value="">All levels</option>
          <option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option>
        </Select>
        <Select aria-label="Sort" value={sort} onChange={(e) => setSort(e.target.value)}>
          <option value="newest">Newest</option><option value="popular">Most popular</option><option value="title">Title A–Z</option>
        </Select>
      </div>

      {courses.error && <ErrorState error={courses.error} onRetry={() => courses.refetch()} />}
      {courses.isLoading && <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">{[0, 1, 2].map((i) => <Skeleton key={i} className="h-80" />)}</div>}
      {courses.data && courses.data.content.length === 0 && (
        <EmptyState icon={<SearchX />} title="No course matches these filters"
          action={<Button variant="outline" onClick={() => { setQ(''); setCategoryId(''); setDifficulty('') }}>Clear filters</Button>} />
      )}
      {courses.data && courses.data.content.length > 0 && (
        <>
          <p className="numeric mb-3 text-xs text-muted">{courses.data.totalElements} course(s)</p>
          <div className="stagger grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {courses.data.content.map((c) => <CourseCardView key={c.id} course={c} to={`/courses/${c.id}`} />)}
          </div>
          {courses.data.totalPages > 1 && (
            <div className="mt-8 flex items-center justify-center gap-3">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
              <span className="numeric text-sm text-muted">{page + 1} / {courses.data.totalPages}</span>
              <Button variant="outline" size="sm" disabled={page + 1 >= courses.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
            </div>
          )}
        </>
      )}
    </>
  )
}
