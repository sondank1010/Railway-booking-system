import Link from 'next/link'
import {
  ArrowRight,
  Armchair,
  BusFront,
  MapPinned,
  Route,
  CalendarDays,
  TrainFront,
} from 'lucide-react'
import { PageHeader } from '@/components/admin/admin-ui'
const steps = [
  {
    number: '01',
    icon: BusFront,
    title: 'Tạo phương tiện',
    text: 'Khai báo tàu hoặc xe khách và đơn vị vận hành.',
    href: '/admin/vehicles/new',
    action: 'Thêm phương tiện',
  },
  {
    number: '02',
    icon: Armchair,
    title: 'Cấu hình ghế mẫu',
    text: 'Thêm toa, tầng hoặc khoang. Thiết lập các ghế sẽ dùng cho những chuyến sau.',
    href: '/admin/vehicles',
    action: 'Cấu hình phương tiện',
  },
  {
    number: '03',
    icon: CalendarDays,
    title: 'Lên lịch chuyến đi',
    text: 'Chọn tuyến, phương tiện, giờ đi, giờ đến và giá vé. Ghế của chuyến được tạo tự động.',
    href: '/admin/trips/new',
    action: 'Tạo chuyến đi',
  },
]
export default function AdminPage() {
  return (
    <>
      <PageHeader
        eyebrow="KHÔNG GIAN QUẢN TRỊ"
        title="Sẵn sàng cho hành trình tiếp theo."
        description="Cấu hình phương tiện trước, lên lịch chuyến sau. Mọi thứ bắt đầu từ một sơ đồ ghế rõ ràng."
        action={
          <Link
            className="admin-btn admin-btn-primary"
            href="/admin/vehicles/new"
          >
            Thêm phương tiện <ArrowRight size={16} />
          </Link>
        }
      />
      <section className="admin-workflow">
        <div className="admin-section-title">
          <h2>Thiết lập vận hành</h2>
          <span>3 bước để bắt đầu</span>
        </div>
        <div className="admin-workflow-grid">
          {steps.map((step) => (
            <article key={step.number} className="admin-workflow-card">
              <div className="admin-card-top">
                <span className="admin-tile-icon">
                  <step.icon size={23} />
                </span>
                <span className="admin-step-number">{step.number}</span>
              </div>
              <h3>{step.title}</h3>
              <p>{step.text}</p>
              <Link href={step.href}>
                {step.action}
                <ArrowRight size={16} />
              </Link>
            </article>
          ))}
        </div>
      </section>
      <div className="admin-home-grid">
        <section className="admin-panel">
          <div className="admin-section-title">
            <h2>Dữ liệu nền</h2>
            <span>Chuẩn bị trước khi tạo chuyến</span>
          </div>
          <Link className="admin-quick-link" href="/admin/stations">
            <MapPinned size={22} />
            <div>
              <strong>Ga & bến xe</strong>
              <p>Quản lý các điểm đón và trả khách.</p>
            </div>
            <ArrowRight size={17} />
          </Link>
          <Link className="admin-quick-link" href="/admin/routes">
            <Route size={22} />
            <div>
              <strong>Tuyến đường</strong>
              <p>Thiết lập nơi đi và nơi đến.</p>
            </div>
            <ArrowRight size={17} />
          </Link>
        </section>
        <section className="admin-panel admin-flow-explainer">
          <TrainFront size={26} />
          <h2>Ghế mẫu và ghế trong chuyến</h2>
          <p>
            Ghế mẫu mô tả cấu hình phương tiện. Khi tạo chuyến, hệ thống lấy các
            ghế mẫu đang hoạt động để tạo bộ ghế riêng cho chuyến đó.
          </p>
          <div className="admin-flow-pills">
            <span>Phương tiện</span>
            <ArrowRight size={13} />
            <span>Ghế mẫu</span>
            <ArrowRight size={13} />
            <span>Ghế chuyến</span>
          </div>
        </section>
      </div>
    </>
  )
}
