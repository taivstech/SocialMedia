import React, { useEffect } from 'react'
import { Users, UserCheck, Clock, MessageSquare } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import Loading from '../components/ui/Loading'
import OnlineStatus from '../components/ui/OnlineStatus'
import { useDispatch, useSelector } from 'react-redux'
import { startDirectConversation } from '../redux/slices/chatSlice'
import { 
  fetchFollowers, 
  fetchFollowing, 
  fetchReceivedRequests,
  acceptFollowRequest,
  rejectFollowRequest,
  unfollowUser,
  removeFollower
} from '../redux/slices/userSlice'
import toast from 'react-hot-toast'
import moment from 'moment'

const Connections = () => {
  const navigate = useNavigate();
  useAuth();
  const dispatch = useDispatch();
  
  const { followers, following, receivedRequests, isLoading } = useSelector((state) => state.users);
  
  const [currentTab, setCurrentTab] = React.useState('followers');

  useEffect(() => {
    // Fetch all connection data
    dispatch(fetchFollowers());
    dispatch(fetchFollowing());
    dispatch(fetchReceivedRequests());
  }, [dispatch]);

  const handleAcceptRequest = async (followerUserId) => {
    try {
      await dispatch(acceptFollowRequest(followerUserId)).unwrap();
      toast.success('Follow request accepted!');
      // Re-fetch to update lists
      dispatch(fetchFollowers());
      dispatch(fetchReceivedRequests());
    } catch (error) {
      toast.error(error || 'Failed to accept request');
    }
  };

  const handleRejectRequest = async (followerUserId) => {
    try {
      await dispatch(rejectFollowRequest(followerUserId)).unwrap();
      toast.success('Follow request rejected');
      dispatch(fetchReceivedRequests());
    } catch (error) {
      toast.error(error || 'Failed to reject request');
    }
  };

  const handleUnfollow = async (followedUserId) => {
    try {
      await dispatch(unfollowUser(followedUserId)).unwrap();
      toast.success('Unfollowed successfully');
      dispatch(fetchFollowing());
    } catch (error) {
      toast.error(error || 'Failed to unfollow');
    }
  };

  const handleRemoveFollower = async (followerUserId) => {
    try {
      await dispatch(removeFollower(followerUserId)).unwrap();
      toast.success('Removed follower');
      dispatch(fetchFollowers());
    } catch (error) {
      toast.error(error || 'Failed to remove follower');
    }
  };

  const tabs = [
    { label: 'Followers', value: 'followers', data: followers, icon: Users },
    { label: 'Following', value: 'following', data: following, icon: UserCheck },
    { label: 'Pending Requests', value: 'pending', data: receivedRequests, icon: Clock },
  ];

  const currentTabData = tabs.find(tab => tab.value === currentTab);
  const currentData = currentTabData?.data || [];

  return (
    <div className='min-h-screen bg-slate-50'>
      <div className='max-w-6xl mx-auto p-6'>
        {/* Title */}
        <div className='mb-8'>
          <h1 className='text-3xl font-bold text-slate-900 mb-2'>Connections</h1>
          <p className='text-slate-600'>Manage your network and discover new connections</p>
        </div>

        {/* Stats */}
        <div className='flex flex-wrap gap-6 mb-8'>
          {tabs.map((tab) => (
            <div 
              key={tab.value}
              className='flex flex-col items-center justify-center gap-1 border h-24 w-40 border-gray-200 bg-white shadow rounded-lg hover:shadow-md transition'
            >
              <tab.icon className='w-6 h-6 text-indigo-600' />
              <b className='text-2xl text-gray-900'>{tab.data.length}</b>
              <p className='text-slate-600 text-sm'>{tab.label}</p>
            </div>
          ))}
        </div>

        {/* Tabs */}
        <div className='inline-flex flex-wrap items-center border border-gray-200 rounded-lg p-1 bg-white shadow-sm mb-6'>
          {tabs.map((tab) => (
            <button 
              onClick={() => setCurrentTab(tab.value)} 
              key={tab.value} 
              className={`cursor-pointer flex items-center gap-2 px-4 py-2 text-sm rounded-md transition-colors ${
                currentTab === tab.value 
                  ? 'bg-indigo-600 text-white font-medium shadow-sm' 
                  : 'text-gray-600 hover:text-gray-900 hover:bg-gray-50'
              }`}
            >  
              <tab.icon className='w-4 h-4'/>
              <span>{tab.label}</span>
              <span className={`text-xs px-2 py-0.5 rounded-full ${
                currentTab === tab.value
                  ? 'bg-indigo-500 text-white'
                  : 'bg-gray-100 text-gray-700'
              }`}>
                {tab.data.length}
              </span>
            </button>
          ))}
        </div>
        
        {/* Users List */}
        {isLoading ? (
          <Loading height='60vh'/>
        ) : currentData.length === 0 ? (
          <div className='bg-white rounded-lg p-12 text-center shadow'>
            <Users className='w-16 h-16 mx-auto mb-4 text-gray-300' />
            <p className='text-gray-500 text-lg'>
              No {currentTab} yet
            </p>
            <p className='text-gray-400 text-sm mt-2'>
              {currentTab === 'pending' ? 'No pending follow requests' : 'Start connecting with people!'}
            </p>
          </div>
        ) : (
          <div className='grid grid-cols-1 md:grid-cols-2 gap-4'>
            {currentData.map((item) => {
              // From userSlice we normalize follow DTOs to camelCase
              const userId = item.userId;
              const username = item.username;
              const avatar = item.avatar;
              const name = item.name;
              const timestamp = currentTab === 'pending' ? item.requestedAt : item.followedAt;
              
              return (
                <div 
                  key={userId} 
                  className='bg-white p-5 flex gap-4 shadow-sm hover:shadow-md rounded-lg transition border border-gray-100'
                >
                  {avatar ? (
                    <img 
                      src={avatar} 
                      alt={username} 
                      className='rounded-full w-14 h-14 object-cover flex-shrink-0 cursor-pointer'
                      onClick={() => navigate(`/profile/${userId}`)}
                    />
                  ) : (
                    <div 
                      className='w-14 h-14 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold text-lg flex-shrink-0 cursor-pointer'
                      onClick={() => navigate(`/profile/${userId}`)}
                    >
                      {username?.charAt(0).toUpperCase() || 'U'}
                    </div>
                  )}
                  
                  <div className='flex-1 min-w-0'>
                    <p 
                      className='font-semibold text-gray-900 cursor-pointer hover:text-indigo-600 transition truncate'
                      onClick={() => navigate(`/profile/${userId}`)}
                    >
                      {name || username}
                    </p>
                    <p className='text-sm text-gray-500 truncate'>@{username}</p>
                    {timestamp && (
                      <p className='text-xs text-gray-400 mt-1'>
                        {currentTab === 'pending' ? 'Requested' : 'Connected'} {moment(timestamp).fromNow()}
                      </p>
                    )}
                    <OnlineStatus userId={userId} className='mt-2' />
                  </div>

                  <div className='flex flex-col gap-2 justify-center'>
                    {currentTab === 'pending' ? (
                      <>
                        <button 
                          onClick={() => handleAcceptRequest(userId)}
                          className='px-4 py-1.5 text-xs rounded-md bg-green-600 hover:bg-green-700 text-white transition font-medium whitespace-nowrap'
                        >
                          Accept
                        </button>
                        <button 
                          onClick={() => handleRejectRequest(userId)}
                          className='px-4 py-1.5 text-xs rounded-md border border-red-300 hover:bg-red-50 text-red-600 transition whitespace-nowrap'
                        >
                          Reject
                        </button>
                      </>
                    ) : currentTab === 'following' ? (
                      <>
                        <button 
                          onClick={() => navigate(`/profile/${userId}`)}
                          className='px-4 py-1.5 text-xs rounded-md bg-indigo-600 hover:bg-indigo-700 text-white transition font-medium whitespace-nowrap'
                        >
                          View Profile
                        </button>
                        <button 
                          onClick={() => handleUnfollow(userId)}
                          className='px-4 py-1.5 text-xs rounded-md border border-gray-300 hover:bg-gray-50 text-gray-700 transition whitespace-nowrap'
                        >
                          Unfollow
                        </button>
                      </>
                    ) : (
                      <>
                        <button 
                          onClick={() => navigate(`/profile/${userId}`)}
                          className='px-4 py-1.5 text-xs rounded-md bg-indigo-600 hover:bg-indigo-700 text-white transition font-medium whitespace-nowrap'
                        >
                          View Profile
                        </button>
                        <button 
                          onClick={() => handleRemoveFollower(userId)}
                          className='px-4 py-1.5 text-xs rounded-md border border-red-300 hover:bg-red-50 text-red-600 transition whitespace-nowrap'
                        >
                          Remove
                        </button>
                        <button 
                          onClick={() => {
                            dispatch(startDirectConversation(userId))
                              .unwrap()
                              .then((conv) => navigate(`/messages/${conv.id}`))
                              .catch(() => toast.error('Failed to start conversation'));
                          }}
                          className='px-4 py-1.5 text-xs rounded-md border border-gray-300 hover:bg-gray-50 text-gray-700 transition flex items-center gap-1 justify-center whitespace-nowrap'
                        >
                          <MessageSquare className='w-3 h-3'/>
                          Message
                        </button>
                      </>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  )
}

export default Connections
