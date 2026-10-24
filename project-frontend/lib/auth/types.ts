export interface AppUser {
  id: string
  email: string
  firstName: string
  lastName: string
  phone: string | null
  role: 'USER' | 'ADMIN'
  status: 'ACTIVE' | 'LOCKED' | 'INACTIVE'
}

export type AuthSession =
  | { status: 'guest'; user: null }
  | { status: 'profile-required'; user: null }
  | { status: 'authenticated'; user: AppUser }

export interface ProfileInput {
  firstName: string
  lastName: string
  phone: string | null
}

export const GUEST_SESSION: AuthSession = { status: 'guest', user: null }
