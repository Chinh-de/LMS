import { Navigate } from 'react-router'
import { homeFor } from '@/shared/lib/access'
import { useProfile } from './session'

export default function HomePage() {
  const { profile } = useProfile()
  return profile ? <Navigate to={homeFor(profile)} replace /> : null
}
