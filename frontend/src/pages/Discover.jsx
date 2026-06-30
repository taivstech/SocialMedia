import React, { useEffect } from 'react'
import { useDispatch, useSelector } from 'react-redux';
import { searchProfiles } from '../redux/slices/userSlice';
import { Search } from 'lucide-react';
import UserCard from '../components/ui/UserCard';
import Loading from '../components/ui/Loading';
import toast from 'react-hot-toast';

const Discover = () => {
  const dispatch = useDispatch();
  const { searchResults, isLoading } = useSelector((state) => state.users);
  
  const [input, setInput] = React.useState('');
  const [loading, setLoading] = React.useState(false);

  useEffect(() => {
    // No "suggested users" endpoint in backend currently.
    // Keep discover as search-only to match backend contracts.
  }, []);

  const handleSearch = async (e) => {
    if (e.key === 'Enter' && input.trim()) {
      setLoading(true);
      try {
        await dispatch(searchProfiles(input.trim())).unwrap();
      } catch (error) {
        toast.error(error || 'Search failed');
      } finally {
        setLoading(false);
      }
    }
  };

  const displayUsers = input.trim() ? searchResults : [];
  
  return (
    <div className='min-h-screen bg-gradient-to-b from-slate-50 to-white'>
      <div className='max-w-6xl mx-auto p-6'>
        {/* Title */}
        <div className='mb-8'>
          <h1 className='text-3xl font-bold text-slate-900 mb-2'>Discover People</h1>
          <p className='text-slate-600'>
            {input.trim() ? `Search results for "${input}"` : 'Connect with people and grow your network'}
          </p>
        </div>

        {/* Search Bar */}
        <div className='mb-8 shadow-md rounded-md border border-slate-200/60 bg-white/80'>
          <div className='p-6'>
            <div className='relative'>
              <Search className='absolute left-3 top-1/2 transform -translate-y-1/2 text-slate-400 w-5 h-5'/>
              <input type="text" placeholder='Search people by name, username, bio, or location...' className='pl-10 sm:pl-12
              py-2 w-full border border-gray-300 rounded-md max-sm:text-sm' onChange={(e) => setInput(e.target.value)} 
              value={input} onKeyUp={handleSearch}/>
            </div>
          </div>
        </div>
      {/* Users Grid */}
      {loading || isLoading ? (
        <Loading height='60vh'/>
      ) : displayUsers.length === 0 ? (
        <div className='text-center py-12'>
          <p className='text-gray-500'>
            {input.trim() ? 'No users found' : 'No suggested users'}
          </p>
        </div>
      ) : (
        <div className='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6'>
          {displayUsers.map((user) => (
            <UserCard user={user} key={user.id}/>
          ))}
        </div>
      )}

      </div>
    </div>
  )
}

export default Discover