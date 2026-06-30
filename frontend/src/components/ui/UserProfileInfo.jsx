import { Calendar, MapPin, PenBox, Verified, UserPlus, MessageCircle, Check } from 'lucide-react'
import React from 'react'
import { useNavigate } from 'react-router-dom'
import { useDispatch } from 'react-redux'
import { cancelFollowRequest, fetchProfile, sendFollowRequest, unfollowUser } from '../../redux/slices/userSlice'
import { startDirectConversation } from '../../redux/slices/chatSlice'
import OnlineStatus from './OnlineStatus'
import moment from 'moment'
import toast from 'react-hot-toast'

const UserProfileInfo = ({ user, posts, isOwnProfile, setShowEdit }) => {
  const navigate = useNavigate();
  const dispatch = useDispatch();

  const handleFollow = async () => {
    try {
      // Backend follow system is request-based:
      // - If already following, call unfollow
      // - Otherwise, send follow request
      if (user?.isFollowing) {
        await dispatch(unfollowUser(user.id)).unwrap();
        toast.success('Unfollowed');
      } else if (user?.isRequested) {
        await dispatch(cancelFollowRequest(user.id)).unwrap();
        toast.success('Request cancelled');
      } else {
        await dispatch(sendFollowRequest(user.id)).unwrap();
        toast.success(user?.isPrivate ? 'Follow request sent!' : 'Following!');
      }
      // Refresh profile to update relationship + canViewContent
      await dispatch(fetchProfile(user.id)).unwrap();
    } catch {
      toast.error('Failed to follow user');
    }
  };

  return (
    <div className='relative py-4 px-6 md:px-8 bg-white'>
        <div className='flex flex-col md:flex-row items-start gap-6'>
            {/* Profile Picture */}
            <div className='w-32 h-32 border-4 border-white shadow-lg absolute -top-16 rounded-full overflow-hidden bg-gradient-to-br from-indigo-500 to-purple-600'>
                {user.profilePicture && !String(user.profilePicture).includes('stub-url.com') ? (
                    <img 
                        src={user.profilePicture} 
                        alt={user.username} 
                        className='w-full h-full object-cover' 
                        onError={(e) => {
                          // fallback to initials avatar if URL is not resolvable
                          e.currentTarget.style.display = 'none';
                        }}
                    />
                ) : (
                    <div className='w-full h-full flex items-center justify-center text-white font-bold text-4xl'>
                        {user.username?.charAt(0).toUpperCase() || 'U'}
                    </div>
                )}
            </div>

            <div className='w-full pt-16 md:pt-0 md:pl-36'>
                <div className='flex flex-col md:flex-row items-start justify-between gap-4'>
                    <div className='flex-1'>
                        <div className='flex items-center gap-3'>
                            <h1 className='text-2xl font-bold text-gray-900'>{user.username || 'User'}</h1>
                            {user.verified && <Verified className='w-6 h-6 text-blue-500'/>}
                        </div>
                        <p className='text-gray-600'>@{user.username || 'user'}</p>
                        <OnlineStatus userId={user.id} className='mt-2' />
                    </div>

                    {/* Action Buttons */}
                    <div className='flex gap-2 flex-shrink-0'>
                        {isOwnProfile ? (
                            <button 
                                onClick={() => setShowEdit(true)} 
                                className='flex items-center gap-2 border border-gray-300 hover:bg-gray-50 px-4 py-2 rounded-lg font-medium transition-colors cursor-pointer'
                            > 
                                <PenBox className='w-4 h-4'/>
                                Edit Profile
                            </button>
                        ) : (
                            <>
                                <button 
                                    onClick={handleFollow}
                                    className={`flex items-center gap-2 px-4 py-2 rounded-lg font-medium transition-colors ${
                                        user.isFollowing
                                            ? 'bg-gray-200 text-gray-700 hover:bg-gray-300'
                                            : user.isRequested
                                              ? 'bg-gray-200 text-gray-700 hover:bg-gray-300'
                                              : 'bg-indigo-600 text-white hover:bg-indigo-700'
                                    }`}
                                >
                                    {user.isFollowing ? (
                                        <>
                                            <Check className='w-4 h-4'/>
                                            Following
                                        </>
                                    ) : user.isRequested ? (
                                        <>Requested</>
                                    ) : (
                                        <>
                                            <UserPlus className='w-4 h-4'/>
                                            Follow
                                        </>
                                    )}
                                </button>
                                
                                <button 
                                    onClick={() => {
                                      dispatch(startDirectConversation(user.id))
                                        .unwrap()
                                        .then((conv) => navigate(`/messages/${conv.id}`))
                                        .catch(() => toast.error('Failed to start conversation'));
                                    }}
                                    className='flex items-center gap-2 border border-indigo-500 text-indigo-600 hover:bg-indigo-50 px-4 py-2 rounded-lg font-medium transition-colors'
                                >
                                    <MessageCircle className='w-4 h-4'/>
                                    Message
                                </button>
                            </>
                        )}
                    </div>
                </div>

                <p className='text-gray-700 text-sm max-w-2xl mt-4'>
                    {user.bio || (isOwnProfile ? 'Add a bio to tell people about yourself' : 'No bio yet')}
                </p>

                <div className='flex flex-wrap items-center gap-x-6 gap-y-2 text-sm text-gray-500 mt-4'>
                    {user.location && (
                        <span className='flex items-center gap-1.5'>
                            <MapPin className='w-4 h-4'/>
                            {user.location}
                        </span>
                    )}
                    <span className='flex items-center gap-1.5'>
                        <Calendar className='w-4 h-4'/>
                      {/* Backend ProfileResponse doesn't include createdAt; show DOB if present */}
                      {user.dob ? (
                        <>DOB <span className='font-medium'>{moment(user.dob).format('YYYY-MM-DD')}</span></>
                      ) : (
                        <>Profile</>
                      )}
                    </span>
                </div>

                <div className='flex items-center gap-6 mt-6 border-t border-gray-200 pt-4'>
                    <div>
                        <span className='sm:text-xl font-bold text-gray-900'>{user.postsCount ?? posts.length}</span>
                        <span className='text-xs sm:text-sm text-gray-500 ml-1.5'>Posts</span>
                    </div>
                    <div>
                        <span className='sm:text-xl font-bold text-gray-900'>{user.followersCount ?? 0}</span>
                        <span className='text-xs sm:text-sm text-gray-500 ml-1.5'>Followers</span>
                    </div>
                    <div>
                        <span className='sm:text-xl font-bold text-gray-900'>{user.followingCount ?? 0}</span>
                        <span className='text-xs sm:text-sm text-gray-500 ml-1.5'>Following</span>
                    </div>
                </div>
            </div>
        </div>
    </div>
  )
}

export default UserProfileInfo