import { NavLink, Route, Routes, Navigate } from 'react-router-dom'
import ChallengePage from './pages/ChallengePage.jsx'
import GamePage from './pages/GamePage.jsx'
import LeaderboardPage from './pages/LeaderboardPage.jsx'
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
          {/* The challenge is the headline mode, so it leads the nav and owns "/". */}
          <NavLink to="/challenge" className={navClass}>
            20-Roll Challenge
          </NavLink>
          <NavLink to="/leaderboard" className={navClass}>
            Leaderboard
          </NavLink>
          <NavLink to="/game" className={navClass}>
            Free Play
          </NavLink>
          <NavLink to="/simulator" className={navClass}>
            Simulator
          </NavLink>
          <NavLink to="/help" className={navClass}>
            How to Play
          </NavLink>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/challenge" replace />} />
          <Route path="/challenge" element={<ChallengePage />} />
          <Route path="/leaderboard" element={<LeaderboardPage />} />
          <Route path="/game" element={<GamePage />} />
          <Route path="/simulator" element={<SimulatorPage />} />
          <Route path="/help" element={<HelpPage />} />
        </Routes>
      </main>
    </div>
  )
}
