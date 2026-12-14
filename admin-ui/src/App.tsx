import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { AppLayout } from '@/layout/AppLayout'
import { MediaPage } from '@/pages/MediaPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { PlaylistsPage } from '@/pages/PlaylistsPage'
import { ScreensPage } from '@/pages/ScreensPage'
import { SettingsPage } from '@/pages/SettingsPage'

/** URL → page. Every page renders inside AppLayout (sidebar, header). */
export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/media" replace />} />
          <Route path="media" element={<MediaPage />} />
          <Route path="playlists" element={<PlaylistsPage />} />
          <Route path="screens" element={<ScreensPage />} />
          <Route path="settings" element={<SettingsPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
