import React from "react";
import { useNavigate } from "react-router-dom";
import { useDispatch } from "react-redux";
import { useAuth } from "../context/AuthContext";
import { createPost } from "../redux/slices/postSlice";
import { fileAPI } from "../api/api";
import { X, Image, Loader2 } from "lucide-react";
import toast from "react-hot-toast";

const CreatePost = () => {
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { user } = useAuth();
  
  const [content, setContent] = React.useState("");
  const [images, setImages] = React.useState([]);
  const [loading, setLoading] = React.useState(false);
  const [uploadProgress, setUploadProgress] = React.useState(0);
  const [visibility, setVisibility] = React.useState("PUBLIC");

  const handleSubmit = async () => {
    if (!content.trim() && images.length === 0) {
      toast.error('Please add some content or images');
      return;
    }

    setLoading(true);
    try {
      // 1. Upload media to backend
      const imageFileIds = [];
      const videoFileIds = [];
      for (let i = 0; i < images.length; i++) {
        const file = images[i];
        const response = await fileAPI.uploadFile(images[i], (progressEvent) => {
          const percentCompleted = Math.round((progressEvent.loaded * 100) / progressEvent.total);
          setUploadProgress(percentCompleted);
        });

        const uploaded = response.data.result;
        const id = uploaded.id;
        const contentType = uploaded.content_type || uploaded.contentType || file.type || '';

        if (contentType.startsWith('video/')) videoFileIds.push(String(id));
        else imageFileIds.push(String(id));
      }

      // 2. Create post (backend expects image_file_ids / video_file_ids)
      await dispatch(createPost({
        content: content.trim(),
        image_file_ids: imageFileIds,
        video_file_ids: videoFileIds,
        visibility: visibility
      })).unwrap();

      toast.success('Post created successfully!');
      navigate('/');
    } catch (error) {
      console.error('Failed to create post:', error);
      toast.error(error?.message || 'Failed to create post');
    } finally {
      setLoading(false);
      setUploadProgress(0);
    }
  };


  return (
    <div className="min-h-screen bg-gradient-to-b from-slate-50 to-white">
      <div className="max-w-6xl mx-auto p-6">
        {/* Title */}
        <div className="mb-8">
          <h1 className="text-3xl font-bold text-slate-900 mb-2">
            Create Post
          </h1>
          <p className="text-slate-600">Share your thoughts with the world</p>
        </div>
        {/* Post Form */}
        <div className="max-w-lg bg-white p-4 sm:p-8 sm:pb-3 rounded-xl shadow-md space-y-4">
          {/* Header */}
          <div className="flex items-center gap-3">
            {user?.profilePicture ? (
              <img
                src={user.profilePicture}
                alt={user.username}
                className="w-12 h-12 rounded-full object-cover shadow"
              />
            ) : (
              <div className='w-12 h-12 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold text-lg'>
                {user?.username?.charAt(0).toUpperCase() || 'U'}
              </div>
            )}
            <div>
              <h2 className="font-semibold">{user?.username || 'User'}</h2>
              <div className="flex items-center gap-2">
                <span className="text-sm text-gray-500">@{user?.username || 'user'}</span>
                <span className="text-gray-300">•</span>
                <select
                  value={visibility}
                  onChange={(e) => setVisibility(e.target.value)}
                  className="text-xs bg-slate-100 hover:bg-slate-200 border border-slate-300 rounded px-1.5 py-0.5 font-medium text-slate-700 cursor-pointer focus:outline-none focus:ring-1 focus:ring-indigo-500"
                >
                  <option value="PUBLIC">🌐 Public</option>
                  <option value="FRIEND">👥 Friends</option>
                  <option value="PRIVATE">🔒 Private</option>
                </select>
              </div>
            </div>
          </div>

          {/* text area */}
          <textarea
            className="
              w-full resize-none
              border border-transparent
              focus:border-transparent
              focus:outline-none
              focus:ring-0
              text-sm
              placeholder-gray-400"
            placeholder="What's happening?"
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />

          {/* Image Upload */}
          {images.length > 0 && (
            <div className="flex flex-wrap gap-2 mt-4">
              {images.map((image, i) => (
                <div key={i} className="relative group">
                  <img
                    src={URL.createObjectURL(image)}
                    className="h-20 rounded-md"
                    alt=""
                  />
                  <div
                    onClick={() =>
                      setImages(images.filter((_, index) => index !== i))
                    }
                    className="absolute hidden group-hover:flex justify-center items-center top-0 right-0 bottom-0 left-0 
                  bg-black/40 rounded-md cursor-pointer"
                  >
                    <X className="w-6 h-6 text-white" />
                  </div>
                </div>
              ))}
            </div>
          )}
          {/* Bottom bar */}
          <div className="flex items-center justify-between pt-3 border-t border-gray-300">
            <label
              htmlFor="images"
              className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-700 transition cursor-pointer"
            >
              <Image className="size-6" />
            </label>

            <input
              type="file"
              id="images"
              accept="image/*"
              hidden
              multiple
              onChange={(e) =>
                setImages((prev) => [...prev, ...Array.from(e.target.files)])
              }
            />

            <button 
              disabled={loading || (!content.trim() && images.length === 0)} 
              onClick={handleSubmit}
              className="text-sm bg-gradient-to-r from-indigo-500 to-purple-600 hover:from-indigo-600 hover:to-purple-700
                active:scale-95 transition text-white font-medium px-8 py-2 rounded-md cursor-pointer
                disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
            >
              {loading ? (
                <>
                  <Loader2 className='w-4 h-4 animate-spin' />
                  {uploadProgress > 0 ? `Uploading ${uploadProgress}%` : 'Publishing...'}
                </>
              ) : (
                'Publish Post'
              )}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default CreatePost;
