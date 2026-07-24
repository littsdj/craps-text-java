import { NavLink, Route, Routes, Navigate } from 'react-router-dom'
import GamePage from './pages/GamePage.jsx'
import SimulatorPage from './pages/SimulatorPage.jsx'
import HelpPage from './pages/HelpPage.jsx'
import './App.css'

const navClass = ({ isActive }) => (isActive ? 'active' : '')

export default function App() {
  return (
    <div className="app">
      <header className="app-header">
        <h1>Craps Table</h1>
        <nav>
          <NavLink to="/game" className={navClass}>
            Play
          </NavLink>
          <NavLink to="/simulator" className={navClass}>
            Strategy Simulator
          </NavLink>
          <NavLink to="/help" className={navClass}>
            How to Play
          </NavLink>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/game" replace />} />
          <Route path="/game" element={<GamePage />} />
          <Route path="/simulator" element={<SimulatorPage />} />
          <Route path="/help" element={<HelpPage />} />
        </Routes>
      </main>
    </div>
  )
}
