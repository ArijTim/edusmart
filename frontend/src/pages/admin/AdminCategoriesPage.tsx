import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { ConfirmDialog, Dialog } from '@/components/ui/dialog'
import { SkeletonList } from '@/components/ui/feedback'
import { Field, Input, Textarea } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { useCategories } from '@/hooks/queries'
import { api, fieldErrors } from '@/lib/api'
import type { Category } from '@/types/api'

export default function AdminCategoriesPage() {
  const categories = useCategories()
  const [editing, setEditing] = useState<Category | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Category | null>(null)
  const remove = useApiMutation((id: number) => api.delete(`/admin/categories/${id}`), { invalidate: [['categories']], success: 'Category deleted', onSuccess: () => setDeleting(null) })
  return (
    <>
      <PageHeader eyebrow="Administration" title="Categories" description="Used to organise the course catalog." actions={<Button onClick={() => setEditing('new')}><Plus /> New category</Button>} />
      {categories.isLoading && <SkeletonList rows={3} />}
      <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-3">
        {categories.data?.map((c) => (
          <article key={c.id} className="rounded-2xl border border-line bg-surface p-5">
            <div className="flex items-start gap-2">
              <div className="flex-1"><h3 className="font-display text-lg font-semibold">{c.name}</h3><p className="numeric text-xs text-muted">/{c.slug}</p></div>
              <Button size="icon" variant="ghost" className="size-8" onClick={() => setEditing(c)} aria-label={`Edit ${c.name}`}><Pencil className="size-4" /></Button>
              <Button size="icon" variant="ghost" className="size-8" onClick={() => setDeleting(c)} aria-label={`Delete ${c.name}`}><Trash2 className="size-4" /></Button>
            </div>
            {c.description && <p className="mt-2 text-sm text-muted">{c.description}</p>}
          </article>
        ))}
      </div>
      {editing && <CategoryDialog category={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog open={!!deleting} onOpenChange={() => setDeleting(null)} title={`Delete “${deleting?.name}”?`}
        description="Courses using it become uncategorised. This cannot be undone." loading={remove.isPending} onConfirm={() => deleting && remove.mutate(deleting.id)} />
    </>
  )
}

function CategoryDialog({ category, onClose }: { category?: Category; onClose: () => void }) {
  const [name, setName] = useState(category?.name ?? '')
  const [description, setDescription] = useState(category?.description ?? '')
  const save = useApiMutation((body: { name: string; description: string }) =>
    category ? api.put(`/admin/categories/${category.id}`, body) : api.post('/admin/categories', body),
  { invalidate: [['categories']], success: 'Category saved', onSuccess: onClose })
  const errors = fieldErrors(save.error)
  return (
    <Dialog open onOpenChange={onClose} title={category ? 'Edit category' : 'New category'}>
      <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); save.mutate({ name: name.trim(), description }) }}>
        <Field label="Name" error={errors.name}>{(p) => <Input {...p} maxLength={80} value={name} onChange={(e) => setName(e.target.value)} />}</Field>
        <Field label="Description" error={errors.description}>{(p) => <Textarea {...p} className="min-h-20" maxLength={500} value={description} onChange={(e) => setDescription(e.target.value)} />}</Field>
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>Cancel</Button><Button type="submit" loading={save.isPending} disabled={!name.trim()}>Save</Button></div>
      </form>
    </Dialog>
  )
}
