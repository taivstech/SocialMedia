import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate, Link } from 'react-router-dom';
import { register } from '../redux/slices/authSlice';
import { assets } from '../assets/assets.js';
import { Star, Mail, Lock, User, Loader2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { authAPI } from '../api/api';
import { generateCodeChallengeS256, generateCodeVerifier } from '../utils/pkce';

const Register = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { isLoading, error } = useSelector((state) => state.auth);
  
  const [formData, setFormData] = useState({
    username: '',
    email: '',
    password: '',
    confirmPassword: '',
  });

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    
    if (!formData.username || !formData.email || !formData.password || !formData.confirmPassword) {
      toast.error('Please fill in all fields');
      return;
    }

    if (formData.password !== formData.confirmPassword) {
      toast.error('Passwords do not match');
      return;
    }

    if (formData.password.length < 8) {
      toast.error('Password must be at least 8 characters');
      return;
    }

    try {
      const { confirmPassword: _confirmPassword, ...registerData } = formData;
      await dispatch(register(registerData)).unwrap();
      toast.success('Registration successful!');
      navigate('/');
    } catch (err) {
      toast.error(err || 'Registration failed');
    }
  };

  const handleGoogleSignup = async () => {
    try {
      const clientId = import.meta.env.VITE_GOOGLE_CLIENT_ID;
      const redirectUri = `${window.location.origin}/authenticate`;
      if (!clientId) {
        toast.error('Missing Google client id');
        return;
      }

      const stateResp = await authAPI.getOutboundOAuthState();
      const { state, state_signature: stateSignature } = stateResp.data.result || {};
      if (!state || !stateSignature) {
        toast.error('Failed to initialize OAuth state');
        return;
      }

      const codeVerifier = generateCodeVerifier();
      const codeChallenge = await generateCodeChallengeS256(codeVerifier);

      sessionStorage.setItem('oauth_google_state', state);
      sessionStorage.setItem('oauth_google_state_signature', stateSignature);
      sessionStorage.setItem('oauth_google_code_verifier', codeVerifier);
      sessionStorage.setItem('oauth_google_redirect_uri', redirectUri);
      sessionStorage.setItem('oauth_google_ts', String(Date.now()));

      const url = new URL('https://accounts.google.com/o/oauth2/v2/auth');
      url.searchParams.set('client_id', clientId);
      url.searchParams.set('redirect_uri', redirectUri);
      url.searchParams.set('response_type', 'code');
      url.searchParams.set('scope', 'openid email profile');
      url.searchParams.set('access_type', 'offline');
      url.searchParams.set('prompt', 'consent');
      url.searchParams.set('state', state);
      url.searchParams.set('code_challenge', codeChallenge);
      url.searchParams.set('code_challenge_method', 'S256');

      window.location.assign(url.toString());
    } catch (e) {
      toast.error(e?.response?.data?.message || 'Google signup init failed');
    }
  };

  return (
    <div className='min-h-screen flex flex-col md:flex-row'>
      <img src={assets.bgImage} alt="" className='absolute top-0 left-0 -z-1 w-full h-full object-cover' />
      
      <div className='flex-1 flex flex-col items-start justify-between p-6 md:p-10 lg:pl-40 relative z-10'>
        <img src={assets.avicii1} alt="" className='h-12 object-contain' />
        <div>
          <div className='mb-6'>
            <img src={assets.group_users} alt="" className='h-8 md:h-10 mb-2' />
            <div className='flex gap-1 mb-2'>
              {Array(5).fill(0).map((_, index) => (
                <Star key={index} className='size-4 md:size-4.5 text-transparent fill-amber-500' />
              ))}
            </div>
            <p className='text-sm text-gray-600'>Used by 12k+ developers</p>
          </div>
          <h1 className='text-3xl md:text-6xl md:pb-2 font-bold bg-gradient-to-r from-indigo-950 to-indigo-800 bg-clip-text text-transparent'>
            Join our amazing community
          </h1>
          <p className='text-xl md:text-3xl text-indigo-900 max-w-72 md:max-w-md'>
            Start connecting with people worldwide.
          </p>
        </div>
        <span className='md:h-10'></span>
      </div>

      <div className='flex-1 flex items-center justify-center p-6 sm:p-10 relative z-10'>
        <div className='w-full max-w-md bg-white rounded-2xl shadow-xl p-8'>
          <h2 className='text-3xl font-bold text-gray-900 mb-6 text-center'>Create Account</h2>
          
          <form onSubmit={handleSubmit} className='space-y-4'>
            <div>
              <label className='block text-sm font-medium text-gray-700 mb-2'>Username</label>
              <div className='relative'>
                <User className='absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400' size={20} />
                <input
                  type="text"
                  name="username"
                  value={formData.username}
                  onChange={handleChange}
                  className='w-full pl-10 pr-4 py-3 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
                  placeholder='johndoe'
                  required
                />
              </div>
            </div>

            <div>
              <label className='block text-sm font-medium text-gray-700 mb-2'>Email</label>
              <div className='relative'>
                <Mail className='absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400' size={20} />
                <input
                  type="email"
                  name="email"
                  value={formData.email}
                  onChange={handleChange}
                  className='w-full pl-10 pr-4 py-3 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
                  placeholder='your@email.com'
                  required
                />
              </div>
            </div>

            <div>
              <label className='block text-sm font-medium text-gray-700 mb-2'>Password</label>
              <div className='relative'>
                <Lock className='absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400' size={20} />
                <input
                  type="password"
                  name="password"
                  value={formData.password}
                  onChange={handleChange}
                  className='w-full pl-10 pr-4 py-3 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
                  placeholder='••••••••'
                  required
                  minLength={8}
                />
              </div>
            </div>

            <div>
              <label className='block text-sm font-medium text-gray-700 mb-2'>Confirm Password</label>
              <div className='relative'>
                <Lock className='absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400' size={20} />
                <input
                  type="password"
                  name="confirmPassword"
                  value={formData.confirmPassword}
                  onChange={handleChange}
                  className='w-full pl-10 pr-4 py-3 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
                  placeholder='••••••••'
                  required
                  minLength={8}
                />
              </div>
            </div>

            {error && (
              <div className='bg-red-50 text-red-600 text-sm p-3 rounded-lg'>
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={isLoading}
              className='w-full bg-indigo-600 text-white py-3 rounded-lg font-semibold hover:bg-indigo-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center'
            >
              {isLoading ? (
                <>
                  <Loader2 className='animate-spin mr-2' size={20} />
                  Creating account...
                </>
              ) : (
                'Sign Up'
              )}
            </button>
          </form>

          <div className='mt-6'>
            <div className='relative'>
              <div className='absolute inset-0 flex items-center'>
                <div className='w-full border-t border-gray-300'></div>
              </div>
              <div className='relative flex justify-center text-sm'>
                <span className='px-2 bg-white text-gray-500'>Or continue with</span>
              </div>
            </div>

            <button
              onClick={handleGoogleSignup}
              className='mt-4 w-full flex items-center justify-center gap-3 bg-white border border-gray-300 text-gray-700 py-3 rounded-lg font-semibold hover:bg-gray-50 transition-colors'
            >
              <img src="https://www.google.com/favicon.ico" alt="Google" className='w-5 h-5' />
              Google
            </button>
          </div>

          <p className='mt-6 text-center text-sm text-gray-600'>
            Already have an account?{' '}
            <Link to="/login" className='text-indigo-600 hover:text-indigo-700 font-semibold'>
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};

export default Register;
