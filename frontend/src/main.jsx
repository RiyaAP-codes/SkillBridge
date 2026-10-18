import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import SkillBridgeApp from './SkillBridgeApp.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <SkillBridgeApp />
  </StrictMode>,
)
