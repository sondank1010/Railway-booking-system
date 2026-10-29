'use client'
import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { adminRequest } from '@/lib/admin/client'
import { Modal, Notice } from './admin-ui'
export function VehicleDelete({ id }: { id: string }) {
  const router = useRouter()
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function remove() {
    setBusy(true)
    setError('')
    try {
      await adminRequest(`vehicles/${id}`, 'DELETE')
      router.push('/admin/vehicles')
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <>
      <button
        className="admin-btn admin-btn-danger"
        onClick={() => setOpen(true)}
      >
        Xóa phương tiện
      </button>
      {open && (
        <Modal
          title="Xóa phương tiện?"
          onClose={() => {
            if (!busy) setOpen(false)
          }}
        >
          <p className="admin-quiet">
            Phương tiện có khu vực, ghế hoặc đã được chuyến sử dụng có thể không
            xóa được. Bạn có thể chuyển trạng thái sang ngừng hoạt động.
          </p>
          {error && <Notice error>{error}</Notice>}
          <div className="admin-form-actions">
            <button
              className="admin-btn"
              disabled={busy}
              onClick={() => setOpen(false)}
            >
              Giữ lại
            </button>
            <button
              className="admin-btn admin-btn-danger"
              disabled={busy}
              onClick={remove}
            >
              {busy ? 'Đang xóa…' : 'Xác nhận xóa'}
            </button>
          </div>
        </Modal>
      )}
    </>
  )
}
