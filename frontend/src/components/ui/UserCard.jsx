import React from 'react'
import { useNavigate } from 'react-router-dom'
import { useDispatch } from 'react-redux'
import { useAuth } from '../../context/AuthContext'
import { sendFollowRequest } from '../../redux/slices/userSlice'
import { startDirectConversation } from '../../redux/slices/chatSlice'
import OnlineStatus from './OnlineStatus'
import { MapPin, MessageCircle, UserPlus } from 'lucide-react'
import toast from 'react-hot-toast'

const UserCard = ({ user }) => {
    const navigate = useNavigate();
    const dispatch = useDispatch();
    const { user: currentUser } = useAuth();

    // Simple follow request - backend handles the logic
    const handleFollow = async () => {
        try {
            await dispatch(sendFollowRequest(user.id)).unwrap();
            toast.success('Follow request sent!');
        } catch (error) {
            toast.error(error || 'Failed to send follow request');
        }
    };

    const handleMessage = () => {
        dispatch(startDirectConversation(user.id))
          .unwrap()
          .then((conv) => navigate(`/messages/${conv.id}`))
          .catch(() => toast.error('Failed to start conversation'));
    };
    return (
    <div 
        key={user.id} 
        className='bg-white p-6 flex flex-col justify-between w-full sm:w-80 shadow-md hover:shadow-lg border border-gray-200 rounded-xl transition cursor-pointer'
        onClick={() => navigate(`/profile/${user.id}`)}
    >
        <div className='text-center'>
            {user.profilePicture ? (
                <img 
                    src={user.profilePicture} 
                    alt={user.username} 
                    className='rounded-full w-20 h-20 shadow-md mx-auto object-cover' 
                />
            ) : (
                <div className='w-20 h-20 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold text-2xl mx-auto shadow-md'>
                    {user.username?.charAt(0).toUpperCase() || 'U'}
                </div>
            )}
            <p className='mt-4 font-semibold text-lg'>{user.username}</p>
            <p className='text-gray-500 text-sm'>@{user.username}</p>
            {user.bio && <p className='text-gray-600 mt-2 text-center text-sm px-4 line-clamp-2'>{user.bio}</p>}
            
            {/* Online Status */}
            <div className='flex justify-center mt-2'>
                <OnlineStatus userId={user.id} />
            </div>
        </div>

        <div className='flex items-center justify-center gap-2 mt-4 text-xs text-gray-600 flex-wrap'>
            {user.location && (
                <div className='flex items-center gap-1 border border-gray-300 rounded-full px-3 py-1'>
                    <MapPin className='w-3 h-3'/> {user.location}
                </div>
            )}
            <div className='flex items-center gap-1 border border-gray-300 rounded-full px-3 py-1'>
                <span className='font-semibold'>{user.followersCount || 0}</span> Followers 
            </div>
        </div>

        <div className='flex mt-4 gap-2' onClick={(e) => e.stopPropagation()}>
            {/* Follow Button - sends follow request */}
            {currentUser?.id !== user.id && (
              <button 
                  onClick={handleFollow}
                  className='flex-1 py-2 rounded-md flex justify-center items-center gap-2 
                      bg-gradient-to-r from-indigo-500 to-purple-600 hover:from-indigo-600 hover:to-purple-700 text-white
                      active:scale-95 transition cursor-pointer font-medium'
              >
                  <UserPlus className='w-4 h-4'/> Follow
              </button>
            )}

            {/* Message Button */}
            <button 
                onClick={handleMessage}
                className='flex items-center justify-center px-4 border-2 border-indigo-500 text-indigo-600 hover:bg-indigo-50 group rounded-md 
                cursor-pointer active:scale-95 transition'
                title='Send message'
            >
                <MessageCircle className='w-5 h-5 group-hover:scale-105 transition'/>
            </button>
        </div>
    </div>
  )
}

export default UserCard