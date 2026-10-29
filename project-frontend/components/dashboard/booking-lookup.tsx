'use client'

import { Search, Ticket } from 'lucide-react'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

export function BookingLookup() {
  const [code, setCode] = useState('')
  const [contact, setContact] = useState('')
  const [submitted, setSubmitted] = useState(false)

  const invalid = submitted && (!code.trim() || !contact.trim())

  return (
    <section
      id="ve-cua-toi"
      aria-labelledby="lookup-title"
      className="scroll-mt-4 rounded-xl border bg-card p-5"
    >
      <div className="flex items-center gap-3">
        <span className="flex size-10 items-center justify-center rounded-lg bg-primary-soft text-primary">
          <Ticket className="size-5" aria-hidden="true" />
        </span>
        <div>
          <h2 id="lookup-title" className="text-lg font-bold">
            Tra cứu đặt chỗ
          </h2>
          <p className="text-sm text-muted-foreground">Không cần đăng nhập</p>
        </div>
      </div>

      <form
        className="mt-5 flex flex-col gap-4"
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          setSubmitted(true)
        }}
      >
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="booking-code">Mã đặt chỗ</Label>
          <Input
            id="booking-code"
            value={code}
            onChange={(event) => setCode(event.target.value.toUpperCase())}
            placeholder="Ví dụ: RG7K2P9X"
            aria-invalid={submitted && !code.trim()}
            className="h-10"
          />
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="booking-contact">Số điện thoại hoặc email</Label>
          <Input
            id="booking-contact"
            value={contact}
            onChange={(event) => setContact(event.target.value)}
            placeholder="Dùng khi đặt vé"
            aria-invalid={submitted && !contact.trim()}
            className="h-10"
          />
        </div>
        {invalid && (
          <p role="alert" className="text-sm text-destructive">
            Vui lòng nhập đủ mã đặt chỗ và thông tin liên hệ.
          </p>
        )}
        <Button type="submit" variant="outline" className="h-10 border-primary text-primary hover:bg-primary-soft hover:text-primary">
          <Search aria-hidden="true" />
          Tra cứu vé
        </Button>
      </form>
    </section>
  )
}
