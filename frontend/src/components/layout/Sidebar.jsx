import React from 'react'
import { assets } from '../../assets/assets'
import { Link, useNavigate } from 'react-router-dom'
import { useDispatch } from 'react-redux'
import { useAuth } from '../../context/AuthContext'
import { logout as logoutAction } from '../../redux/slices/authSlice'
import MenuItems from './MenuItems';
import NotificationDropdown from '../ui/NotificationDropdown';
import { CirclePlus, LogOut, User } from 'lucide-react';
import toast from 'react-hot-toast';

const Sidebar = ({ sidebarOpen, setSidebarOpen }) => {
  
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { user } = useAuth();

  const handleLogout = async () => {
    try {
      await dispatch(logoutAction()).unwrap();
      toast.success('Logged out successfully');
      navigate('/login');
    } catch {
      toast.error('Logout failed');
    }
  };

  return (
    <div
      className={`w-60 xl:w-72 bg-white border-r border-gray-200 flex flex-col justify-between 
      items-center max-sm:absolute top-0 bottom-0 z-20 h-screen overflow-y-auto flex-shrink-0
      ${sidebarOpen ? 'translate-x-0' : 'max-sm:-translate-x-full'} transition-all duration-300 ease-in-out`}
    >
      <div className='w-full'>
        <img onClick={() => navigate('/')} src={assets.avicii1} className="w-20 ml-7 my-2 cursor-pointer"alt=''/>
        <hr className='border-gray-300 mb-8'/>
        
        <MenuItems setSidebarOpen={setSidebarOpen}/>
        
        <Link to='/create-post' className='flex items-center justify-center gap-2 py-2.5 mt-6 mx-6 rounded-lg bg-gradient-to-r
        from-indigo-500 to-purple-600 hover:from-indigo-700 hover:to-purple-800 actice:scale-95 transition text-white cursor-pointer
        '>
          <CirclePlus className='w-5 h-5'/>
          Create Post
        </Link>
      </div>

        {/* User Profile */}
        <div className='w-full'>
          
          {/* User Profile */}
          <div className='border-t border-gray-200 p-4 px-7 flex items-center justify-between'>
          <div className='flex items-center gap-3 flex-1'>
            {user?.profilePicture && !String(user.profilePicture).includes('stub-url.com') ? (
              <img 
                src={user.profilePicture} 
                alt={user.username}
                className='w-10 h-10 rounded-full object-cover'
                onError={(e) => {
                  e.currentTarget.style.display = 'none';
                }}
              />
            ) : (
              <div className='w-10 h-10 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold'>
                {user?.username?.charAt(0).toUpperCase() || 'U'}
              </div>
            )}
            <div className='flex-1 min-w-0'>
              <h1 className='text-sm font-medium truncate'>{user?.username || 'User'}</h1>
              <p className='text-xs text-gray-500 truncate'>@{user?.username || 'user'}</p>
            </div>
          </div>
          <LogOut 
            onClick={handleLogout} 
            className='w-5 h-5 text-gray-400 hover:text-red-600 transition cursor-pointer flex-shrink-0'
            title='Logout'
          />
          </div>
        </div>

    </div>
  )
}

export default Sidebar
