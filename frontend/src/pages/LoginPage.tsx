
import { useNavigate } from 'react-router-dom';
import type { FormEvent } from 'react';
import Button from '../components/Button';
import Input from '../components/Input';
import './LoginPage.css';

export default function LoginPage() {
  const navigate = useNavigate();

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    navigate('/events');
  }

  return (
    <main className="login-page">
      <section className="login-brand">
        <div className="brand-logo">campus events.</div>

        <div className="brand-content">
          <span className="brand-tag">YOUR CAMPUS, YOUR COMMUNITY</span>

          <h1>Discover. Connect. Participate.</h1>

          <p>
            Explore campus events, meet new people and
            make the most of your university experience.
          </p>
        </div>

        <p className="brand-footer">
          Campus Event Registration & Waiting List
        </p>
      </section>

      <section className="login-section">
        <div className="login-form-container">
          <span className="login-tag">STUDENT PORTAL</span>

          <h2>Welcome back!</h2>

          <p className="login-description">
            Sign in to discover upcoming campus events.
          </p>

          <form className="login-form" onSubmit={handleSubmit}>
            <Input
              label="University email"
              type="email"
              name="email"
              placeholder="student@university.edu"
              autoComplete="username"
              required
            />

            <Input
              label="Password"
              type="password"
              name="password"
              placeholder="Enter your password"
              autoComplete="current-password"
              required
            />

            <Button type="submit" fullWidth>
              Sign in
            </Button>
          </form>

          <p className="login-footer">
            Use your university account to sign in.
          </p>
        </div>
      </section>
    </main>
  );
}
