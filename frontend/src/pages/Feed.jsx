import React, { useEffect, useState } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { fetchFeed } from '../redux/slices/postSlice'
import { fetchStories } from '../redux/slices/storySlice'
import Loading from '../components/ui/Loading';
import StoriesBar from '../components/ui/StoriesBar';
import PostCard from '../components/ui/PostCard';
import { assets } from '../assets/assets';
import RecentMessages from '../components/ui/RecentMessages';
import toast from 'react-hot-toast';

const Feed = () => {
  const dispatch = useDispatch();
  const { items: posts, isLoading, currentPage, totalPages } = useSelector((state) => state.posts);
  const [isLoadingMore, setIsLoadingMore] = useState(false);

  useEffect(() => {
    // Fetch initial feed
    dispatch(fetchFeed({ page: 0, size: 10 }))
      .unwrap()
      .catch((error) => {
        toast.error('Failed to load feed');
        console.error('Feed error:', error);
      });

    // Fetch stories
    dispatch(fetchStories())
      .unwrap()
      .catch((error) => {
        console.error('Stories error:', error);
      });
  }, [dispatch]);

  const handleLoadMore = async () => {
    if (isLoadingMore || currentPage >= totalPages - 1) return;
    
    setIsLoadingMore(true);
    try {
      await dispatch(fetchFeed({ page: currentPage + 1, size: 10 })).unwrap();
    } catch (error) {
      toast.error('Failed to load more posts' + (error ? `: ${error}` : ''));
    } finally {
      setIsLoadingMore(false);
    }
  };

  if (isLoading && posts.length === 0) {
    return <Loading />;
  }

  return (
    <div className='h-full overflow-y-scroll no-scrollbar py-10 xl:pr-5 flex items-start justify-center xl:gap-8'>  
      {/* Stories and Postlist */}
      <div className='max-w-2xl w-full'>
        <StoriesBar />
        <div className='p-4 space-y-6'>
          {posts.length === 0 ? (
            <div className='bg-white rounded-lg p-8 text-center'>
              <p className='text-gray-500'>No posts yet. Create your first post!</p>
            </div>
          ) : (
            posts.map((post) => (
              <PostCard key={post.id} post={post} /> 
            ))
          )}
          
          {/* Load More Button */}
          {currentPage < totalPages - 1 && (
            <button
              onClick={handleLoadMore}
              disabled={isLoadingMore}
              className='w-full py-3 bg-white hover:bg-gray-50 text-gray-700 font-medium rounded-lg transition-colors disabled:opacity-50'
            >
              {isLoadingMore ? 'Loading...' : 'Load More Posts'}
            </button>
          )}
        </div>
      </div>
      
      {/* Right Sidebar */}
      <div className='max-xl:hidden sticky top-0'>
        <div className='max-w-xs bg-white text-xs p-4 rounded-md inline-flex flex-col gap-2 shadow'>
          <h3 className='text-slate-800 font-semibold'>Sponsored</h3>
          <img src={assets.sponsored_img} className='w-full h-auto rounded-md' alt="" />
          <p className='text-slate-600'>Email marketing</p>
          <p className='text-slate-400'>Supercharge your marketing with a powerful, easy-to-use platform built for results.</p>
        </div>
        <RecentMessages />
      </div>
    </div>
  );
}

export default Feed;