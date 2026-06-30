import React, { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useDispatch, useSelector } from 'react-redux';
import { useAuth } from '../../context/AuthContext';
import { likePost, addComment, fetchComments, fetchReplies, toggleCommentLike } from '../../redux/slices/postSlice';
import OnlineStatus from './OnlineStatus';
import { BadgeCheck, Heart, MessageCircle, Share2, Send } from 'lucide-react'
import moment from 'moment'
import toast from 'react-hot-toast';
import SharePostModal from "./SharePostModal";

const PostCard = ({ post }) => {
    const dispatch = useDispatch();
    const navigate = useNavigate();
    useAuth(); // keep auth context initialized (token refresh, websocket) - no direct usage here
    
    const [showComments, setShowComments] = useState(false);
    const [commentText, setCommentText] = useState('');
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [showShare, setShowShare] = useState(false);
    const [replyTo, setReplyTo] = useState(null); // { commentId, username }
    const [replyText, setReplyText] = useState('');
    const [openReplies, setOpenReplies] = useState({}); // { [commentId]: boolean }

    const commentsState = useSelector((s) => s.posts.commentsByPost?.[post.id]);
    const comments = useMemo(() => commentsState?.items || [], [commentsState?.items]);
    const repliesByComment = useSelector((s) => s.posts.repliesByComment || {});

    const visibleReplies = useMemo(() => {
      const map = {};
      for (const c of comments) {
        const state = repliesByComment[c.id];
        map[c.id] = state?.items || [];
      }
      return map;
    }, [comments, repliesByComment]);

    const handleReplySubmit = async (e) => {
      e.preventDefault();
      if (!replyTo?.commentId) return;
      if (!replyText.trim()) return;

      setIsSubmitting(true);
      try {
        await dispatch(addComment({ postId: post.id, content: replyText.trim(), parentCommentId: replyTo.commentId })).unwrap();
        setReplyText('');
        setReplyTo(null);
        toast.success('Reply added');
      } catch {
        toast.error('Failed to add reply');
      } finally {
        setIsSubmitting(false);
      }
    };

    const handleToggleReplies = async (comment) => {
      const id = comment.id;
      setOpenReplies((prev) => ({ ...prev, [id]: !prev[id] }));
      const alreadyLoaded = Boolean(repliesByComment[id]?.items?.length);
      if (!alreadyLoaded && (comment.replyCount || 0) > 0) {
        dispatch(fetchReplies({ commentId: id, page: 0, size: 10 }));
      }
    };
    const commentsLoading = Boolean(commentsState?.isLoading);
    const commentsError = commentsState?.error;

    const postWithHashtags = post.content?.replace(/(#\w+)/g, '<span class="text-indigo-600">$1</span>') || '';

    const handleLike = async () => {
        try {
            await dispatch(likePost(post.id)).unwrap();
        } catch {
            toast.error('Failed to like post');
        }
    };

    const handleComment = async (e) => {
        e.preventDefault();
        if (!commentText.trim()) return;

        setIsSubmitting(true);
        try {
            await dispatch(addComment({ postId: post.id, content: commentText })).unwrap();
            setCommentText('');
            toast.success('Comment added');
        } catch {
            toast.error('Failed to add comment');
        } finally {
            setIsSubmitting(false);
        }
    };

    useEffect(() => {
        if (!showComments) return;
        // fetch comments when user opens the comment drawer
        dispatch(fetchComments({ postId: post.id, page: 0, size: 20 }));
    }, [showComments, dispatch, post.id]);

  return (
    <div className='bg-white rounded-xl shadow p-4 space-y-4 w-full'>
        {/* User Info */}
        <div 
            onClick={() => navigate(`/profile/${post.author_id || post.authorId}`)} 
            className='inline-flex items-center gap-3 cursor-pointer hover:opacity-80 transition'
        >
            {(post.author_avatar || post.authorAvatar) ? (
                <img 
                    src={post.author_avatar || post.authorAvatar} 
                    alt={post.author_username || post.authorUsername} 
                    className='w-10 h-10 rounded-full object-cover shadow' 
                />
            ) : (
                <div className='w-10 h-10 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold'>
                    {(post.author_username || post.authorUsername || 'U').charAt(0).toUpperCase()}
                </div>
            )}
            <div className='flex-1 min-w-0'>
                <div className='flex items-center space-x-1'>
                    <span className='font-medium'>{post.author_username || post.authorUsername || 'User'}</span>
                </div>
                <div className='text-gray-500 text-xs flex items-center gap-2'>
                    <span>@{post.author_username || post.authorUsername || 'user'}</span>
                    <span>•</span>
                    <span>{moment(post.createdAt).fromNow()}</span>
                    {(post.author_id || post.authorId) && (
                        <>
                            <span>•</span>
                            <OnlineStatus userId={post.author_id || post.authorId} />
                        </>
                    )}
                </div>
            </div>
        </div>

        {/* Post Content */}
        {post.content && (
            <div 
                className='text-gray-800 text-sm whitespace-pre-line' 
                dangerouslySetInnerHTML={{ __html: postWithHashtags }}
            />
        )}
        
        {/* Images */}
        {((post.image_urls && post.image_urls.length > 0) || (post.imageUrls && post.imageUrls.length > 0) ||
          (post.video_urls && post.video_urls.length > 0) || (post.videoUrls && post.videoUrls.length > 0)) && (
            <div className={`grid gap-2 ${(
              (post.image_urls?.length || post.imageUrls?.length || 0) +
              (post.video_urls?.length || post.videoUrls?.length || 0)
            ) === 1 ? 'grid-cols-1' : 'grid-cols-2'}`}>
                {[...(post.image_urls || post.imageUrls || []), ...(post.video_urls || post.videoUrls || [])].map((url, index) => (
                    <img 
                        key={url || index} 
                        src={url} 
                        alt="" 
                        className={`w-full ${(
                          (post.image_urls?.length || post.imageUrls?.length || 0) +
                          (post.video_urls?.length || post.videoUrls?.length || 0)
                        ) === 1 ? 'max-h-96' : 'h-48'} object-cover rounded-lg`}
                    />
                ))}   
            </div>
        )}

        {/* Actions */}
        <div className='flex items-center gap-6 text-gray-600 text-sm pt-2 border-t border-gray-200'>
            <button 
                onClick={handleLike}
                className='flex items-center gap-1.5 hover:text-red-500 transition'
            >
                <Heart 
                    className={`w-5 h-5 cursor-pointer transition ${
                        (post.is_liked ?? post.isLiked) ? 'text-red-500 fill-red-500' : ''
                    }`}
                />
                <span>{post.likes_count ?? post.likesCount ?? 0}</span>
            </button>
            
            <button 
                onClick={() => setShowComments((v) => !v)}
                className='flex items-center gap-1.5 hover:text-indigo-500 transition'
            >
                <MessageCircle className='w-5 h-5'/>
                <span>{post.comments_count ?? post.commentsCount ?? 0}</span>
            </button>
            
            <button
                onClick={() => setShowShare(true)}
                className='flex items-center gap-1.5 hover:text-green-500 transition'
            >
                <Share2 className='w-5 h-5'/>
                <span>Share</span>
            </button>
        </div>

        {/* Comment Section */}
        {showComments && (
            <div className='border-t border-gray-200 pt-3 space-y-3'>
                <form onSubmit={handleComment} className='flex gap-2'>
                    <input
                        type="text"
                        value={commentText}
                        onChange={(e) => setCommentText(e.target.value)}
                        placeholder='Write a comment...'
                        className='flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
                        disabled={isSubmitting}
                    />
                    <button
                        type="submit"
                        disabled={isSubmitting || !commentText.trim()}
                        className='px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition disabled:opacity-50 disabled:cursor-not-allowed'
                    >
                        <Send className='w-4 h-4' />
                    </button>
                </form>
                
                {commentsLoading ? (
                    <div className='text-sm text-gray-500 text-center py-4'>Loading comments...</div>
                ) : commentsError ? (
                    <div className='text-sm text-red-500 text-center py-4'>{commentsError}</div>
                ) : comments.length === 0 ? (
                    <div className='text-sm text-gray-500 text-center py-4'>No comments yet</div>
                ) : (
                    <div className='space-y-3 max-h-72 overflow-y-auto pr-1'>
                        {comments.map((c) => (
                            <div key={c.id} className='flex gap-3'>
                                {c.userAvatar ? (
                                    <img src={c.userAvatar} alt={c.username} className='w-8 h-8 rounded-full object-cover' />
                                ) : (
                                    <div className='w-8 h-8 rounded-full bg-indigo-500 flex items-center justify-center text-white text-xs font-semibold'>
                                        {(c.username || 'U').charAt(0).toUpperCase()}
                                    </div>
                                )}
                                <div className='flex-1 min-w-0'>
                                    <div className='flex items-center gap-2'>
                                        <button
                                            type="button"
                                            onClick={() => c.userId && navigate(`/profile/${c.userId}`)}
                                            className='text-sm font-semibold text-gray-900 hover:text-indigo-600 transition truncate'
                                        >
                                            {c.userName || c.username || 'User'}
                                        </button>
                                        <span className='text-xs text-gray-400'>
                                            {c.timeAgo || (c.createdAt ? moment(c.createdAt).fromNow() : '')}
                                        </span>
                                    </div>
                                    <p className='text-sm text-gray-700 whitespace-pre-wrap break-words'>{c.content}</p>

                                    <div className="mt-1 flex items-center gap-4 text-xs text-gray-500">
                                        <button
                                            type="button"
                                            onClick={() => dispatch(toggleCommentLike({ commentId: c.id, postId: post.id }))}
                                            className={`inline-flex items-center gap-1 hover:text-red-600 transition ${
                                                c.isLiked ? 'text-red-600' : ''
                                            }`}
                                        >
                                            <Heart className={`w-3.5 h-3.5 ${c.isLiked ? 'fill-red-600' : ''}`} />
                                            <span>{c.likesCount || 0}</span>
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() => {
                                                setReplyTo({ commentId: c.id, username: c.username });
                                                setReplyText('');
                                            }}
                                            className="hover:text-indigo-600 transition"
                                        >
                                            Reply
                                        </button>

                                        {(c.replyCount || 0) > 0 && (
                                            <button
                                                type="button"
                                                onClick={() => handleToggleReplies(c)}
                                                className="hover:text-indigo-600 transition"
                                            >
                                                {openReplies[c.id] ? 'Hide replies' : `View replies (${c.replyCount})`}
                                            </button>
                                        )}
                                    </div>

                                    {/* Replies */}
                                    {openReplies[c.id] && (
                                        <div className="mt-2 space-y-2 pl-4 border-l border-gray-200">
                                            {repliesByComment[c.id]?.isLoading ? (
                                                <div className="text-xs text-gray-500">Loading replies...</div>
                                            ) : repliesByComment[c.id]?.error ? (
                                                <div className="text-xs text-red-500">{repliesByComment[c.id]?.error}</div>
                                            ) : (visibleReplies[c.id] || []).length === 0 ? (
                                                <div className="text-xs text-gray-500">No replies</div>
                                            ) : (
                                                (visibleReplies[c.id] || []).map((r) => (
                                                    <div key={r.id} className="flex gap-2">
                                                        {r.userAvatar ? (
                                                            <img src={r.userAvatar} alt={r.username} className="w-6 h-6 rounded-full object-cover" />
                                                        ) : (
                                                            <div className="w-6 h-6 rounded-full bg-indigo-500 flex items-center justify-center text-white text-[10px] font-semibold">
                                                                {(r.username || 'U').charAt(0).toUpperCase()}
                                                            </div>
                                                        )}
                                                        <div className="min-w-0 flex-1">
                                                            <div className="flex items-center gap-2">
                                                                <button
                                                                    type="button"
                                                                    onClick={() => r.userId && navigate(`/profile/${r.userId}`)}
                                                                    className="text-xs font-semibold text-gray-900 hover:text-indigo-600 transition truncate"
                                                                >
                                                                    {r.userName || r.username || 'User'}
                                                                </button>
                                                                <span className="text-[10px] text-gray-400">
                                                                    {r.timeAgo || (r.createdAt ? moment(r.createdAt).fromNow() : '')}
                                                                </span>
                                                            </div>
                                                            <p className="text-xs text-gray-700 whitespace-pre-wrap break-words">{r.content}</p>
                                                            <div className="mt-1 flex items-center gap-3 text-[11px] text-gray-500">
                                                                <button
                                                                    type="button"
                                                                    onClick={() => dispatch(toggleCommentLike({ commentId: r.id, postId: post.id }))}
                                                                    className={`inline-flex items-center gap-1 hover:text-red-600 transition ${
                                                                        r.isLiked ? 'text-red-600' : ''
                                                                    }`}
                                                                >
                                                                    <Heart className={`w-3.5 h-3.5 ${r.isLiked ? 'fill-red-600' : ''}`} />
                                                                    <span>{r.likesCount || 0}</span>
                                                                </button>
                                                            </div>
                                                        </div>
                                                    </div>
                                                ))
                                            )}
                                        </div>
                                    )}

                                    {/* Inline reply composer (only for top-level comments) */}
                                    {replyTo?.commentId === c.id && (
                                        <form onSubmit={handleReplySubmit} className="mt-2 flex gap-2 items-center">
                                            <input
                                                type="text"
                                                value={replyText}
                                                onChange={(e) => setReplyText(e.target.value)}
                                                placeholder={`Reply to @${replyTo.username || 'user'}...`}
                                                className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none"
                                                disabled={isSubmitting}
                                            />
                                            <button
                                                type="submit"
                                                disabled={isSubmitting || !replyText.trim()}
                                                className="px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition disabled:opacity-50 disabled:cursor-not-allowed"
                                            >
                                                <Send className="w-4 h-4" />
                                            </button>
                                            <button
                                                type="button"
                                                onClick={() => {
                                                    setReplyTo(null);
                                                    setReplyText('');
                                                }}
                                                className="px-2 py-2 text-sm text-gray-600 hover:text-gray-900"
                                            >
                                                Cancel
                                            </button>
                                        </form>
                                    )}
                                </div>
                            </div>
                        ))}
                    </div>
                )}

            </div>
        )}

        {showShare && (
            <SharePostModal
                post={post}
                onClose={() => setShowShare(false)}
            />
        )}
    </div>
  );
}

export default PostCard;