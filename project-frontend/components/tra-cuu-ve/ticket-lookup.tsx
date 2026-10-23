'use client'

import {
  ArrowRight,
  CheckCircle2,
  Clock,
  Printer,
  QrCode,
  RotateCcw,
  Search,
  ShieldCheck,
  Ticket,
  Train,
  User,
  Zap,
} from 'lucide-react'
import { useState } from 'react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

// Dữ liệu mẫu đại diện cho thông tin vé khi tra cứu thành công (State sau khi tìm)
export interface TicketResult {
  ticketCode: string
  contact: string
  passengerName: string
  trainNumber: string
  originStation: string
  destinationStation: string
  departureTime: string
  departureDate: string
  carriageNumber: string
  seatLabel: string
  seatType: string
  priceAmount: number
  status: 'CONFIRMED' | 'HELD' | 'CANCELLED'
  qrData?: string
}

const SAMPLE_TICKET: TicketResult = {
  ticketCode: 'TK-000001',
  contact: '0912345678',
  passengerName: 'Nguyễn Văn A',
  trainNumber: 'SE1 (Bắc - Nam)',
  originStation: 'Ga Hà Nội',
  destinationStation: 'Ga Sài Gòn',
  departureTime: '06:00',
  departureDate: '24/10/2026',
  carriageNumber: 'Toa 04',
  seatLabel: 'Ghế A12',
  seatType: 'Ngồi mềm điều hòa',
  priceAmount: 850000,
  status: 'CONFIRMED',
}

export function TicketLookup() {
  const [ticketCode, setTicketCode] = useState('')
  const [contact, setContact] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [loading, setLoading] = useState(false)
  const [ticketData, setTicketData] = useState<TicketResult | null>(null)
  const [errorMsg, setErrorMsg] = useState<string | null>(null)

  // Xử lý tra cứu vé
  const handleSearch = async (e: React.FormEvent) => {
    e.preventDefault()
    setSubmitted(true)
    setErrorMsg(null)

    const trimmedCode = ticketCode.trim().toUpperCase()
    const trimmedContact = contact.trim()

    if (!trimmedCode || !trimmedContact) {
      return
    }

    setLoading(true)

    // Mô phỏng gọi API backend (GET /api/v1/tickets/by-code/{code})
    setTimeout(() => {
      setLoading(false)
      // Giả lập trả về dữ liệu vé khớp với mã tra cứu
      setTicketData({
        ...SAMPLE_TICKET,
        ticketCode: trimmedCode,
        contact: trimmedContact,
      })
    }, 600)
  }

  // Tự điền mã mẫu để tiện test nhanh cả 2 state
  const handleFillSample = () => {
    setTicketCode('TK-000001')
    setContact('0912345678')
    setErrorMsg(null)
  }

  // Quay về state tìm kiếm
  const handleReset = () => {
    setTicketData(null)
    setSubmitted(false)
  }

  return (
    <div className="w-full">
      {/* ================= STATE 1: TRƯỚC KHI TÌM (FORM 2 CỘT THEO BẢN VẼ) ================= */}
      {!ticketData && (
        <div className="mx-auto w-full max-w-4xl overflow-hidden rounded-2xl border border-border/60 bg-card shadow-lg md:grid md:grid-cols-[1fr_1.3fr]">
          {/* CỘT TRÁI: Nền xanh theo bản vẽ (Primary brand color) */}
          <div className="relative flex flex-col justify-between bg-navy p-8 text-primary-foreground sm:p-10">
            {/* Hiệu ứng nền nhẹ */}
            <div className="absolute inset-0 bg-linear-to-br from-white/10 via-transparent to-black/10 pointer-events-none" />

            <div className="relative z-10">
              <div className="inline-flex size-12 items-center justify-center rounded-xl bg-white/15 backdrop-blur-sm">
                <Train className="size-6 text-white" aria-hidden="true" />
              </div>

              <h1 className="mt-6 text-2xl font-bold tracking-tight sm:text-3xl">
                Tìm vé nhanh
              </h1>
              <p className="mt-3 text-sm leading-relaxed text-white/85">
                Tra cứu thông tin vé điện tử, kiểm tra toa tàu, số ghế và lịch trình chạy tàu chỉ trong vài giây.
              </p>
            </div>

            {/* Các tiện ích tóm tắt */}
            <div className="relative z-10 mt-8 space-y-3 border-t border-white/20 pt-6">
              <div className="flex items-center gap-2.5 text-xs text-white/90">
                <Zap className="size-4 shrink-0 text-white" />
                <span>Không cần đăng nhập tài khoản</span>
              </div>
              <div className="flex items-center gap-2.5 text-xs text-white/90">
                <ShieldCheck className="size-4 shrink-0 text-white" />
                <span>Bảo mật thông tin bằng số điện thoại / email</span>
              </div>
              <div className="flex items-center gap-2.5 text-xs text-white/90">
                <QrCode className="size-4 shrink-0 text-white" />
                <span>Hiển thị mã QR vé điện tử để lên tàu</span>
              </div>
            </div>
          </div>

          {/* CỘT PHẢI: Khối form nhập liệu màu sáng đúng bản vẽ */}
          <div className="flex flex-col justify-center bg-card p-8 sm:p-10">
            <div className="mb-6 flex items-center justify-between">
              <div>
                <h2 className="text-xl font-bold text-foreground">Nhập thông tin vé</h2>
                <p className="mt-1 text-xs text-muted-foreground">
                  Điền mã vé và thông tin liên hệ lúc đặt chỗ
                </p>
              </div>

              {/* Nút bấm nhanh để test dữ liệu mẫu */}
              <button
                type="button"
                onClick={handleFillSample}
                className="text-xs font-medium text-primary hover:underline cursor-pointer"
                title="Bấm để tự điền mã mẫu thử nghiệm"
              >
                + Dùng mã mẫu
              </button>
            </div>

            <form onSubmit={handleSearch} noValidate className="space-y-5">
              {/* Ô 1: Mã vé */}
              <div className="space-y-1.5">
                <Label htmlFor="ticket-code" className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                  Mã vé hoặc mã đặt chỗ <span className="text-destructive">*</span>
                </Label>
                <div className="relative">
                  <Input
                    id="ticket-code"
                    value={ticketCode}
                    onChange={(e) => setTicketCode(e.target.value.toUpperCase())}
                    placeholder="Ví dụ: TK-000001 hoặc RG-8899"
                    className="h-11 pl-3 font-mono uppercase text-sm tracking-wide"
                    aria-invalid={submitted && !ticketCode.trim()}
                  />
                </div>
                {submitted && !ticketCode.trim() && (
                  <p className="text-xs text-destructive">Vui lòng nhập mã vé.</p>
                )}
              </div>

              {/* Ô 2: SĐT hoặc Email */}
              <div className="space-y-1.5">
                <Label htmlFor="contact-info" className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                  Số điện thoại hoặc Email <span className="text-destructive">*</span>
                </Label>
                <Input
                  id="contact-info"
                  value={contact}
                  onChange={(e) => setContact(e.target.value)}
                  placeholder="Dùng khi đăng ký hoặc đặt vé"
                  className="h-11 text-sm"
                  aria-invalid={submitted && !contact.trim()}
                />
                {submitted && !contact.trim() && (
                  <p className="text-xs text-destructive">Vui lòng nhập số điện thoại hoặc email liên hệ.</p>
                )}
              </div>

              {errorMsg && (
                <div className="rounded-lg bg-destructive/10 p-3 text-xs text-destructive">
                  {errorMsg}
                </div>
              )}

              {/* Nút Tìm vé (Bên phải dưới form theo đúng layout bản vẽ) */}
              <div className="pt-2 flex justify-end">
                <Button
                  type="submit"
                  disabled={loading}
                  className="h-11 min-w-35 rounded-lg bg-primary px-6 font-medium text-primary-foreground shadow hover:bg-primary/90 transition-all"
                >
                  {loading ? (
                    <span className="flex items-center gap-2">
                      <RotateCcw className="size-4 animate-spin" />
                      Đang tìm...
                    </span>
                  ) : (
                    <span className="flex items-center gap-2">
                      <Search className="size-4" />
                      Tìm vé
                    </span>
                  )}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ================= STATE 2: SAU KHI TÌM (KẾT QUẢ THÔNG TIN VÉ CHI TIẾT) ================= */}
      {ticketData && (
        <div className="mx-auto w-full max-w-4xl space-y-6">
          {/* Thanh công cụ hành động trên cùng */}
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border bg-card p-4">
            <div className="flex items-center gap-3">
              <span className="flex size-10 items-center justify-center rounded-lg bg-emerald-500/10 text-emerald-600">
                <CheckCircle2 className="size-5" />
              </span>
              <div>
                <p className="text-sm font-semibold text-foreground">Tra cứu vé thành công</p>
                <p className="text-xs text-muted-foreground">
                  Mã vé: <span className="font-mono font-bold text-foreground">{ticketData.ticketCode}</span>
                </p>
              </div>
            </div>

            <div className="flex items-center gap-2">
              <Button
                variant="outline"
                size="sm"
                onClick={handleReset}
                className="h-9 gap-1.5"
              >
                <RotateCcw className="size-3.5" />
                Tra cứu vé khác
              </Button>
              <Button
                size="sm"
                onClick={() => window.print()}
                className="h-9 gap-1.5"
              >
                <Printer className="size-3.5" />
                In vé / Lưu
              </Button>
            </div>
          </div>

          {/* Thẻ vé điện tử chính (Boarding Pass / E-Ticket) */}
          <div className="overflow-hidden rounded-2xl border border-border bg-card shadow-lg">
            {/* Header thẻ vé */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border bg-muted/40 px-6 py-4 sm:px-8">
              <div className="flex items-center gap-3">
                <div className="flex size-9 items-center justify-center rounded-lg bg-primary text-white">
                  <Train className="size-5" />
                </div>
                <div>
                  <h3 className="font-bold text-foreground">VÉ ĐIỆN TỬ TÀU HỎA</h3>
                  <p className="text-xs text-muted-foreground">Hệ thống đường sắt RailGo</p>
                </div>
              </div>

              <div className="flex items-center gap-3">
                <span className="font-mono text-xs text-muted-foreground">Mã: {ticketData.ticketCode}</span>
                <Badge className="bg-emerald-600 text-white hover:bg-emerald-700">
                  ĐÃ XÁC NHẬN
                </Badge>
              </div>
            </div>

            {/* Nội dung chi tiết vé */}
            <div className="p-6 sm:p-8 space-y-8">
              {/* Lộ trình tàu chạy */}
              <div className="rounded-xl bg-primary/5 border border-primary/15 p-5">
                <div className="grid grid-cols-1 items-center gap-6 sm:grid-cols-[1fr_auto_1fr]">
                  {/* Ga đi */}
                  <div>
                    <span className="text-xs font-semibold uppercase text-muted-foreground">Ga đi (Khởi hành)</span>
                    <p className="mt-1 text-xl font-bold text-foreground">{ticketData.originStation}</p>
                    <div className="mt-1 flex items-center gap-2 text-xs text-muted-foreground">
                      <Clock className="size-3.5" />
                      <span>{ticketData.departureTime} · Ngày {ticketData.departureDate}</span>
                    </div>
                  </div>

                  {/* Icon đoàn tàu ở giữa */}
                  <div className="flex flex-col items-center justify-center px-4">
                    <span className="rounded-full bg-primary/10 px-3 py-1 font-mono text-xs font-semibold text-primary">
                      {ticketData.trainNumber}
                    </span>
                    <div className="mt-2 flex items-center gap-2 text-primary">
                      <span className="h-0.5 w-12 bg-primary/30" />
                      <ArrowRight className="size-4 shrink-0" />
                      <span className="h-0.5 w-12 bg-primary/30" />
                    </div>
                  </div>

                  {/* Ga đến */}
                  <div className="sm:text-right">
                    <span className="text-xs font-semibold uppercase text-muted-foreground">Ga đến</span>
                    <p className="mt-1 text-xl font-bold text-foreground">{ticketData.destinationStation}</p>
                    <p className="mt-1 text-xs text-muted-foreground">Theo lịch trình chính thức</p>
                  </div>
                </div>
              </div>

              {/* Thông tin toa xe, số ghế & hành khách */}
              <div className="grid grid-cols-2 gap-4 sm:grid-cols-4 sm:gap-6 border-y border-border py-6">
                <div>
                  <span className="text-xs text-muted-foreground">Toa tàu</span>
                  <p className="mt-1 text-lg font-bold text-foreground">{ticketData.carriageNumber}</p>
                  <span className="text-xs text-muted-foreground">{ticketData.seatType}</span>
                </div>

                <div>
                  <span className="text-xs text-muted-foreground">Chỗ ngồi</span>
                  <p className="mt-1 text-lg font-bold text-primary">{ticketData.seatLabel}</p>
                  <span className="text-xs text-muted-foreground">Số ghế chính thức</span>
                </div>

                <div>
                  <span className="text-xs text-muted-foreground">Hành khách</span>
                  <p className="mt-1 text-base font-semibold text-foreground flex items-center gap-1.5">
                    <User className="size-4 text-muted-foreground" />
                    {ticketData.passengerName}
                  </p>
                  <span className="text-xs text-muted-foreground font-mono">{ticketData.contact}</span>
                </div>

                <div>
                  <span className="text-xs text-muted-foreground">Giá vé</span>
                  <p className="mt-1 text-lg font-bold text-foreground">
                    {ticketData.priceAmount.toLocaleString('vi-VN')} đ
                  </p>
                  <span className="text-xs text-emerald-600 font-medium">Đã thanh toán</span>
                </div>
              </div>

              {/* Phần kiểm soát vé & Mã QR */}
              <div className="flex flex-col items-center justify-between gap-6 sm:flex-row">
                <div className="space-y-1.5 text-center sm:text-left">
                  <div className="flex items-center justify-center sm:justify-start gap-2 text-sm font-semibold text-foreground">
                    <Ticket className="size-4 text-primary" />
                    <span>Lưu ý khi lên tàu</span>
                  </div>
                  <p className="text-xs text-muted-foreground max-w-md leading-relaxed">
                    Vui lòng xuất trình mã QR này kèm theo CCCD/Hộ chiếu bản gốc cho nhân viên soát vé tại cổng kiểm soát ga tàu trước giờ khởi hành ít nhất 20 phút.
                  </p>
                </div>

                {/* Giả lập QR Code */}
                <div className="flex flex-col items-center gap-2 rounded-xl border border-dashed border-border bg-muted/20 p-4">
                  <div className="flex size-28 items-center justify-center rounded-lg bg-white p-2 shadow-sm border border-border">
                    <QrCode className="size-24 text-slate-900" />
                  </div>
                  <span className="font-mono text-[11px] text-muted-foreground tracking-wider">
                    {ticketData.ticketCode}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
