import { BadgeCheck, X } from "lucide-react";
import React, { useEffect } from "react";
import { useDispatch } from "react-redux";
import { viewStory as markStoryViewed } from "../../redux/slices/storySlice";
import moment from "moment";

const StoryViewer = ({ viewStory, setViewStory }) => {
  const dispatch = useDispatch();
  const [progress, setProgress] = React.useState(0);

  useEffect(() => {
    if (!viewStory) return;

    // Mark story as viewed (local only)
    if (viewStory.id) dispatch(markStoryViewed(viewStory.id));

    let timer;
    let progressInterval;

    // Auto-advance for images (videos handle their own timing)
    const isVideo = (viewStory.contentType || '').startsWith('video');
    
    if (!isVideo) {
      setProgress(0);

      const duration = 10000; // 10s for images
      const interval = 100;   // update every 100ms
      let elapsed = 0;

      progressInterval = setInterval(() => {
        elapsed += interval;
        setProgress((elapsed / duration) * 100);
      }, interval);

      timer = setTimeout(() => {
        setViewStory(null);
      }, duration);
    }

    return () => {
      clearTimeout(timer);
      clearInterval(progressInterval);
    };
  }, [viewStory, dispatch]);

  const handleClose = () => {
    setViewStory(null);
  };

  if (!viewStory) return null;

  const renderContent = () => {
    if (!viewStory.fileUrl) {
      return (
        <div className="w-full h-full flex items-center justify-center p-8 text-white text-2xl text-center">
          No content available
        </div>
      );
    }

    const isVideo = (viewStory.contentType || '').startsWith('video');
    
    if (isVideo) {
      return (
        <video
          onEnded={() => setViewStory(null)}
          src={viewStory.fileUrl}
          className="max-h-screen max-w-full"
          controls
          autoPlay
        />
      );
    } else {
      return (
        <img
          src={viewStory.fileUrl}
          alt="Story"
          className="max-w-full max-h-screen object-contain"
        />
      );
    }
  };

  return (
    <div
      className="fixed inset-0 h-screen bg-black bg-opacity-90 z-50 flex items-center justify-center"
      style={{
        backgroundColor:
          viewStory.media_type === "text"
            ? viewStory.background_color
            : "#000000",
      }}
    >
      {/* Progress Bar */}
      <div className="absolute top-0 left-0 w-full h-1 bg-gray-700">
        <div
          className="h-full bg-white transition-all duration-100 ease-linear"
          style={{ width: `${progress}%` }}
        />
      </div>

      {/* User Info - Top left */}
      <div className="absolute top-4 left-4 flex items-center gap-3 p-2 px-4 sm:p-4 sm:px-8 backdrop-blur-2xl rounded bg-black/50">
        {viewStory.userAvatar ? (
          <img
            src={viewStory.userAvatar}
            alt={viewStory.username}
            className="size-7 sm:size-8 rounded-full object-cover border border-white"
          />
        ) : (
          <div className="size-7 sm:size-8 rounded-full bg-indigo-500 flex items-center justify-center text-white text-xs font-semibold border border-white">
            {(viewStory.username || 'U').charAt(0).toUpperCase()}
          </div>
        )}
        <div className="text-white font-medium flex items-center gap-1.5">
          <span>{viewStory.username || 'User'}</span>
          <span className="text-xs text-white/70 ml-2">
            {moment(viewStory.createdAt).fromNow()}
          </span>
        </div>
      </div>

      {/* Close button */}
      <button
        onClick={handleClose}
        className="absolute top-4 right-4 text-white focus:outline-none"
      >
        <X className="w-8 h-8 hover:scale-110 transition cursor-pointer" />
      </button>

      {/* Content Wrapper */}
      <div className="w-[90vw] h-[90vh] flex items-center justify-center">
        {renderContent()}
      </div>
    </div>
  );
};

export default StoryViewer;
