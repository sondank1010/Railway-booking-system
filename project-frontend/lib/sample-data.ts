export const STATIONS = [
  'Hà Nội',
  'Hải Phòng',
  'Lào Cai',
  'Vinh',
  'Đồng Hới',
  'Huế',
  'Đà Nẵng',
  'Quy Nhơn',
  'Nha Trang',
  'Phan Thiết',
  'Sài Gòn',
]

export const SEAT_CLASSES = [
  'Tất cả loại chỗ',
  'Ngồi mềm điều hòa',
  'Giường nằm khoang 6',
  'Giường nằm khoang 4',
]

export const RECENT_SEARCHES = [
  { from: 'Hà Nội', to: 'Sài Gòn' },
  { from: 'Hà Nội', to: 'Đà Nẵng' },
  { from: 'Sài Gòn', to: 'Nha Trang' },
]

export type DepartureStatus = 'on-time' | 'delayed' | 'boarding' | 'departed'

export interface Departure {
  train: string
  destination: string
  time: string
  platform: string
  status: DepartureStatus
  note?: string
}

export const DEPARTURE_STATUS_LABEL: Record<DepartureStatus, string> = {
  'on-time': 'Đúng giờ',
  delayed: 'Chậm',
  boarding: 'Đang lên tàu',
  departed: 'Đã khởi hành',
}

export const DEPARTURES: Departure[] = [
  { train: 'HP1', destination: 'Hải Phòng', time: '06:10', platform: '2', status: 'departed' },
  { train: 'SE7', destination: 'Đà Nẵng', time: '06:00', platform: '5', status: 'departed' },
  { train: 'LC1', destination: 'Lào Cai', time: '21:35', platform: '3', status: 'on-time' },
  { train: 'SE1', destination: 'Sài Gòn', time: '19:20', platform: '1', status: 'boarding' },
  { train: 'SE3', destination: 'Sài Gòn', time: '19:35', platform: '4', status: 'delayed', note: '15 phút' },
  { train: 'SE19', destination: 'Đà Nẵng', time: '20:15', platform: '6', status: 'on-time' },
]

export interface PopularRoute {
  from: string
  to: string
  duration: string
  distance: string
  price: string
  trips: string
}

export const POPULAR_ROUTES: PopularRoute[] = [
  { from: 'Hà Nội', to: 'Sài Gòn', duration: '32 giờ', distance: '1.726 km', price: '1.050.000đ', trips: '10 chuyến/ngày' },
  { from: 'Hà Nội', to: 'Đà Nẵng', duration: '16 giờ', distance: '791 km', price: '620.000đ', trips: '12 chuyến/ngày' },
  { from: 'Hà Nội', to: 'Hải Phòng', duration: '2 giờ 30', distance: '102 km', price: '90.000đ', trips: '8 chuyến/ngày' },
  { from: 'Hà Nội', to: 'Lào Cai', duration: '8 giờ', distance: '296 km', price: '280.000đ', trips: '6 chuyến/ngày' },
  { from: 'Sài Gòn', to: 'Nha Trang', duration: '8 giờ 30', distance: '411 km', price: '360.000đ', trips: '9 chuyến/ngày' },
  { from: 'Đà Nẵng', to: 'Huế', duration: '2 giờ 30', distance: '103 km', price: '75.000đ', trips: '14 chuyến/ngày' },
]

export interface Promotion {
  tag: string
  title: string
  description: string
  code: string
  tone: 'navy' | 'primary' | 'warning'
}

export const PROMOTIONS: Promotion[] = [
  {
    tag: 'Vé khứ hồi',
    title: 'Giảm 10% khi đặt vé khứ hồi',
    description: 'Áp dụng cho tất cả tuyến Bắc - Nam, đặt trước ngày đi tối thiểu 7 ngày.',
    code: 'KHUHOI10',
    tone: 'navy',
  },
  {
    tag: 'Sinh viên',
    title: 'Ưu đãi 15% cho sinh viên',
    description: 'Xuất trình thẻ sinh viên khi lên tàu. Áp dụng cho ghế ngồi mềm điều hòa.',
    code: 'SVDITAU',
    tone: 'primary',
  },
  {
    tag: 'Nhóm đông',
    title: 'Đặt từ 5 vé, tặng 1 vé trẻ em',
    description: 'Dành cho nhóm gia đình và bạn bè cùng đi một chuyến, một toa.',
    code: 'NHOM5',
    tone: 'warning',
  },
]
