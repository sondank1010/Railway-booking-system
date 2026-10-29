import { TripCreate } from '@/components/admin/trip-create'
export default async function Page({
  searchParams,
}: {
  searchParams: Promise<{ vehicle?: string }>
}) {
  const { vehicle } = await searchParams
  return <TripCreate key={vehicle ?? "new"} initialVehicle={vehicle} />
}
