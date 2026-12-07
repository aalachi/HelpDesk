import { NavLink, Route, Routes } from 'react-router-dom';
import Dashboard from './pages/Dashboard';
import TicketsList from './pages/TicketsList';
import TicketForm from './pages/TicketForm';
import TicketDetail from './pages/TicketDetail';
import Techniciens from './pages/Techniciens';

export default function App() {
  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">HD</span>
          <span>HelpDesk</span>
        </div>
        <nav>
          <NavLink to="/" end>Tableau de bord</NavLink>
          <NavLink to="/tickets">Tickets</NavLink>
          <NavLink to="/techniciens">Techniciens</NavLink>
        </nav>
        <a className="sidebar-foot" href="/swagger-ui/index.html" target="_blank" rel="noreferrer">
          Documentation API ↗
        </a>
      </aside>
      <main className="content">
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/tickets" element={<TicketsList />} />
          <Route path="/tickets/nouveau" element={<TicketForm />} />
          <Route path="/tickets/:id" element={<TicketDetail />} />
          <Route path="/tickets/:id/modifier" element={<TicketForm />} />
          <Route path="/techniciens" element={<Techniciens />} />
          <Route path="*" element={<p className="muted">Page introuvable.</p>} />
        </Routes>
      </main>
    </div>
  );
}
