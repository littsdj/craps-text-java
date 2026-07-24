import { NavLink, Route, Routes, Navigate } from 'react-router-dom'
import GamePage from './pages/GamePage.jsx'
import SimulatorPage from './pages/SimulatorPage.jsx'
import './App.css'

export default function App() {
  return (
    <div className="app">
      <header className="app-header">
        <h1>Craps Table</h1>
        <nav>
          <NavLink to="/game" className={({ isActive }) => (isActive ? 'active' : '')}>
            Play
          </NavLink>
          <NavLink to="/simulator" className={({ isActive }) => (isActive ? 'active' : '')}>
            Strategy Simulator
          </NavLink>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/game" replace />} />
          <Route path="/game" element={<GamePage />} />
          <Route path="/simulator" element={<SimulatorPage />} />
        </Routes>
      </main>
    </div>
  )
}
