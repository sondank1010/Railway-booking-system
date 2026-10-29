'use client'
import { useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import {
  AlertCircle,
  ArrowLeft,
  Inbox,
  LoaderCircle,
  RefreshCw,
  X,
} from 'lucide-react'
import { adminRequest } from '@/lib/admin/client'
import { label } from '@/lib/admin/types'
export function useResource<T>(path: string | null) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [revision, setRevision] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    if (!path) {
      setData(null)
      setLoading(false)
      return
    }
    setLoading(true)
    setError('')
    setData(null)
    adminRequest<T>(path, 'GET', undefined, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setData(value)
      })
      .catch((error) => {
        if (!controller.signal.aborted) setError(error.message)
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [path, revision])
  return {
    data,
    error,
    loading,
    reload: () => setRevision((value) => value + 1),
  }
}
export function PageHeader({
  eyebrow,
  title,
  description,
  action,
  back,
}: {
  eyebrow?: string
  title: string
  description: string
  action?: React.ReactNode
  back?: string
}) {
  return (
    <div className="admin-page-heading">
      {back && (
        <Link className="admin-back" href={back}>
          <ArrowLeft size={15} /> Quay lại danh sách
        </Link>
      )}
      <div className="admin-heading-row">
        <div>
          {eyebrow && <p className="admin-eyebrow">{eyebrow}</p>}
          <h1>{title}</h1>
          <p className="admin-description">{description}</p>
        </div>
        {action}
      </div>
    </div>
  )
}
export function Badge({ value }: { value: string }) {
  return (
    <span
      className={`admin-badge ${['ACTIVE', 'ARRIVED'].includes(value) ? 'is-green' : ['SCHEDULED', 'BOARDING', 'DEPARTED'].includes(value) ? 'is-blue' : value === 'MAINTENANCE' ? 'is-amber' : ''}`}
    >
      {label(value)}
    </span>
  )
}
export function Notice({
  children,
  error = false,
}: {
  children: React.ReactNode
  error?: boolean
}) {
  return (
    <div
      className={`admin-notice ${error ? 'is-error' : ''}`}
      role={error ? 'alert' : 'status'}
    >
      <AlertCircle size={17} className="shrink-0" />
      <div>{children}</div>
    </div>
  )
}
export function ResourceState({
  loading,
  error,
  empty,
  reload,
  children,
  emptyText = 'Chưa có dữ liệu. Hãy tạo bản ghi đầu tiên.',
}: {
  loading: boolean
  error: string
  empty?: boolean
  reload: () => void
  children: React.ReactNode
  emptyText?: string
}) {
  if (loading)
    return (
      <div className="admin-empty" role="status">
        <LoaderCircle className="animate-spin" size={24} />
        <p>Đang tải dữ liệu…</p>
      </div>
    )
  if (error)
    return (
      <div className="admin-empty">
        <Notice error>{error}</Notice>
        <button className="admin-btn" onClick={reload}>
          <RefreshCw size={15} /> Thử lại
        </button>
      </div>
    )
  if (empty)
    return (
      <div className="admin-empty">
        <Inbox size={30} />
        <p>{emptyText}</p>
      </div>
    )
  return children
}
export function Field({
  label: text,
  hint,
  children,
}: {
  label: string
  hint?: string
  children: React.ReactNode
}) {
  return (
    <label className="admin-field">
      <span>{text}</span>
      {children}
      {hint && <small>{hint}</small>}
    </label>
  )
}
export function Options({ values }: { values: string[] }) {
  return values.map((value) => (
    <option value={value} key={value}>
      {label(value)}
    </option>
  ))
}
export function Pagination({
  page,
  totalPages,
  total,
  onChange,
}: {
  page: number
  totalPages: number
  total: number
  onChange: (page: number) => void
}) {
  return (
    <div className="admin-pagination">
      <span>
        {total} bản ghi · Trang {page + 1}/{Math.max(totalPages, 1)}
      </span>
      <div>
        <button
          className="admin-btn"
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
        >
          Trước
        </button>
        <button
          className="admin-btn"
          disabled={page + 1 >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          Sau
        </button>
      </div>
    </div>
  )
}
export function Modal({
  title,
  onClose,
  children,
}: {
  title: string
  onClose: () => void
  children: React.ReactNode
}) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const dialog = ref.current!
    dialog.showModal()
    return () => dialog.close()
  }, [])
  return (
    <dialog
      ref={ref}
      className="admin-modal"
      onCancel={(event) => {
        event.preventDefault()
        onClose()
      }}
      aria-label={title}
    >
      <div className="admin-modal-heading">
        <h2>{title}</h2>
        <button
          type="button"
          className="admin-icon-btn"
          aria-label="Đóng"
          onClick={onClose}
        >
          <X size={20} />
        </button>
      </div>
      {children}
    </dialog>
  )
}
export function SaveButton({
  busy,
  children = 'Lưu thay đổi',
}: {
  busy: boolean
  children?: React.ReactNode
}) {
  return (
    <button
      type="submit"
      className="admin-btn admin-btn-primary"
      disabled={busy}
    >
      {busy && <LoaderCircle size={16} className="animate-spin" />}
      {busy ? 'Đang lưu…' : children}
    </button>
  )
}
