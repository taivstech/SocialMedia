import React, { useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import Loading from '../components/ui/Loading';
import PostCard from '../components/ui/PostCard';
import toast from 'react-hot-toast';
import { useDispatch, useSelector } from 'react-redux';
import { fetchPostById } from '../redux/slices/postSlice';

const PostDetail = () => {
  const { postId } = useParams();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const post = useSelector((s) => (postId ? s.posts.byId?.[postId] : null));
  const isLoading = useSelector((s) => Boolean(s.posts.isLoading));

  useEffect(() => {
    if (!postId) return;
    (async () => {
      try {
        await dispatch(fetchPostById(postId)).unwrap();
      } catch (e) {
        toast.error(e || 'Failed to load post');
        navigate('/', { replace: true });
      }
    })();
  }, [dispatch, navigate, postId]);

  if (isLoading) return <Loading height="70vh" />;
  if (!post) return null;

  return (
    <div className="max-w-2xl mx-auto w-full px-4 py-6">
      <PostCard post={post} />
    </div>
  );
};

export default PostDetail;

