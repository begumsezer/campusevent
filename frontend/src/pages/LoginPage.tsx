import {
  Link,
  useNavigate,
  useSearchParams
} from 'react-router-dom';

import { useState, type FormEvent } from 'react';
import { signIn } from '../api/studentApi';

import Button from '../components/Button';
import Input from '../components/Input';

import './LoginPage.css';

export default function LoginPage() {

  const navigate = useNavigate();
  const [params] = useSearchParams();

  const organizerPortal =
    params.get('portal') === 'organizer';

  const [error, setError] = useState('');
  const [pending, setPending] = useState(false);

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>
  ) {

    event.preventDefault();

    if (pending) return;

    const form = new FormData(event.currentTarget);

    setError('');
    setPending(true);

    try {

      const role = await signIn(
        String(form.get('email')),
        String(form.get('password'))
      );

      navigate(role === 'ORGANIZER' ? '/organizer/events' : role === 'ADMIN' ? '/admin' : '/events');

    } catch (error) {

      setError(
        error instanceof Error
          ? error.message
          : 'Sign-in failed.'
      );

    } finally {

      setPending(false);

    }
  }

  return (

    <main className="login-page">

      <section className="login-brand">

        <div className="brand-logo">
          campus events.
        </div>

        <div className="brand-content">

          <span className="brand-tag">
            YOUR CAMPUS, YOUR COMMUNITY
          </span>

          <h1>
            Discover. Connect. Participate.
          </h1>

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

          <span className="login-tag">
            {organizerPortal
              ? 'ORGANIZER PORTAL'
              : 'STUDENT PORTAL'}
          </span>

          <h2>Welcome back!</h2>

          <p className="login-description">
            {organizerPortal
              ? 'Sign in to manage your campus events.'
              : 'Sign in to discover upcoming campus events.'}
          </p>

          <form
            className="login-form"
            onSubmit={handleSubmit}
          >

            <Input
              label="University email"
              type="email"
              name="email"
              placeholder={
                organizerPortal
                  ? 'organizer@university.edu'
                  : 'student@university.edu'
              }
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

            {error && (
              <p role="alert">{error}</p>
            )}

            <Button
              type="submit"
              fullWidth
              disabled={pending}
            >
              {pending
                ? 'Signing in…'
                : 'Sign in'}
            </Button>

          </form>

          <p className="login-footer">

            Use your university account to sign in.

            {' '}

            <Link
              to={
                organizerPortal
                  ? '/login'
                  : '/login?portal=organizer'
              }
              style={{
                textDecoration: 'underline',
                fontWeight: 600
              }}
              onClick={() => setError('')}
            >
              {organizerPortal
                ? 'Student portal'
                : 'Organizer portal'}
            </Link>

          </p>

        </div>

      </section>

    </main>
  );
}
