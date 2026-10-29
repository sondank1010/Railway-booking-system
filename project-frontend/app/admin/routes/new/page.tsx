import { PageHeader } from '@/components/admin/admin-ui'
import { RouteEditor } from '@/components/admin/route-editor'
export default function Page() {
  return (
    <>
      <PageHeader
        back="/admin/routes"
        eyebrow="DỮ LIỆU NỀN / TUYẾN MỚI"
        title="Thêm tuyến"
        description="Chọn nơi đi và nơi đến. Không cần cấu hình điểm dừng trung gian."
      />
      <RouteEditor />
    </>
  )
}
