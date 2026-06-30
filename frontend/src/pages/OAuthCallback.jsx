import React, { useEffect } from 'react';
import { useDispatch } from 'react-redux';
import { useNavigate, useSearchParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import Loading from '../components/ui/Loading';
import { loginWithGoogle } from '../redux/slices/authSlice';

const OAuthCallback = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const [params] = useSearchParams();

  useEffect(() => {
    const code = params.get('code');
    const returnedState = params.get('state');
    if (!code) {
      toast.error('Missing Google OAuth code');
      navigate('/login', { replace: true });
      return;
    }

    const redirectUri = `${window.location.origin}/authenticate`;

    (async () => {
      try {
        const storedState = sessionStorage.getItem('oauth_google_state');
        const stateSignature = sessionStorage.getItem('oauth_google_state_signature');
        const codeVerifier = sessionStorage.getItem('oauth_google_code_verifier');
        const storedRedirectUri = sessionStorage.getItem('oauth_google_redirect_uri');

        if (!returnedState || !storedState || returnedState !== storedState) {
          toast.error('Invalid OAuth state');
          navigate('/login', { replace: true });
          return;
        }

        await dispatch(
          loginWithGoogle({
            code,
            redirectUri: storedRedirectUri || redirectUri,
            codeVerifier,
            state: returnedState,
            stateSignature,
          })
        ).unwrap();

        toast.success('Google login successful!');
        navigate('/', { replace: true });
      } catch (e) {
        toast.error(e || 'Google login failed');
        navigate('/login', { replace: true });
      } finally {
        // prevent replay
        sessionStorage.removeItem('oauth_google_state');
        sessionStorage.removeItem('oauth_google_state_signature');
        sessionStorage.removeItem('oauth_google_code_verifier');
        sessionStorage.removeItem('oauth_google_redirect_uri');
        sessionStorage.removeItem('oauth_google_ts');
      }
    })();
  }, [dispatch, navigate, params]);

  return <Loading height="80vh" />;
};

export default OAuthCallback;

