import { PageHeader } from '@/components/admin/admin-ui'
import { VehicleForm } from '@/components/admin/vehicle-form'
export default function Page() {
  return (
    <>
      <PageHeader
        back="/admin/vehicles"
        eyebrow="PHƯƠNG TIỆN / TẠO MỚI"
        title="Thêm phương tiện"
        description="Bắt đầu với thông tin tàu hoặc xe. Sau khi tạo, bạn sẽ được chuyển sang cấu hình toa và ghế mẫu."
      />
      <div className="admin-form-aside">
        <VehicleForm />
        <aside className="admin-panel admin-aside">
          <h2>Tạo phương tiện có tạo ghế?</h2>
          <p>
            Ở bước này chỉ tạo thông tin phương tiện. Ghế được cấu hình ở bước
            tiếp theo.
          </p>
          <ol>
            <li>Tạo phương tiện.</li>
            <li>Thêm toa / tầng / khoang.</li>
            <li>Thêm ghế mẫu vào từng khu vực.</li>
            <li>Chọn phương tiện khi tạo chuyến để tự sinh ghế của chuyến.</li>
          </ol>
        </aside>
      </div>
    </>
  )
}
