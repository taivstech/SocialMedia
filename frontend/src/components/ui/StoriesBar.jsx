import React, { useEffect, useRef, useState } from "react";
import { useSelector, useDispatch } from "react-redux";
import { fetchStories, fetchStoryById } from "../../redux/slices/storySlice";
import { Plus } from "lucide-react";
import moment from "moment";
import StoryModal from "./StoryModal";
import StoryViewer from "./StoryViewer";
import toast from "react-hot-toast";

const StoriesBar = () => {
  const dispatch = useDispatch();
  const { items: stories } = useSelector((state) => state.stories);
  const [showModal, setShowModal] = useState(false);
  const [viewStory, setViewStory] = useState(null);
  const scrollerRef = useRef(null);

  useEffect(() => {
    // Stories are already fetched in Feed.jsx, but we can refetch if needed
    if (stories.length === 0) {
      dispatch(fetchStories());
    }
  }, [dispatch, stories.length]);

  useEffect(() => {
    const el = scrollerRef.current;
    if (!el) return;

    const onWheel = (e) => {
      // Typical mouse wheel scrolls vertically; translate it to horizontal for story scroller.
      if (Math.abs(e.deltaY) > Math.abs(e.deltaX)) {
        el.scrollLeft += e.deltaY;
        e.preventDefault();
      }
    };

    el.addEventListener("wheel", onWheel, { passive: false });
    return () => el.removeEventListener("wheel", onWheel);
  }, []);

  return (
    <div
      ref={scrollerRef}
      className="w-screen sm:w-[calc(100vw-240px)] lg:max-w-2xl no-scrollbar overflow-x-auto px-4"
    >
      <div className="flex gap-4 pb-5 w-max">
        {/* Create Story Card */}
        <div
          onClick={() => setShowModal(true)}
          className="rounded-lg shadow-sm min-w-[120px] max-w-[120px] max-h-40 aspect-[3/4]
          cursor-pointer hover:shadow-lg transition-all duration-200
          border-2 border-dashed border-indigo-300 bg-gradient-to-b from-indigo-50 to-white"
        >
          <div className="h-full flex flex-col items-center justify-center p-4">
            <div className="size-10 bg-indigo-500 rounded-full flex items-center justify-center mb-3">
              <Plus className="w-5 h-5 text-white" />
            </div>
            <p className="text-sm font-medium text-slate-700 text-center">
              Create Story
            </p>
          </div>
        </div>

        {/* Stories */}
        {stories.map((story) => (
          <div
            key={story.id}
            onClick={async () => {
              try {
                // Fetch full story payload by id (ensures we have fileUrl/contentType even if list returns snake_case)
                const full = await dispatch(fetchStoryById(story.id)).unwrap();
                setViewStory(full);
              } catch (e) {
                toast.error(e || "Failed to open story");
                // Fallback to whatever we already have
                setViewStory(story);
              }
            }}
            className="relative rounded-lg shadow min-w-[120px] max-w-[120px] max-h-40
            cursor-pointer hover:shadow-lg transition-all duration-200
            bg-gradient-to-b from-indigo-500 to-purple-600
            hover:from-indigo-700 hover:to-purple-800 active:scale-95 flex-shrink-0 overflow-hidden"
          >
            {/* Media overlay */}
            {story.fileUrl && (
              <div className="absolute inset-0 z-0 rounded-lg bg-black overflow-hidden">
                {(story.contentType || '').startsWith('image') ? (
                  <img
                    src={story.fileUrl}
                    alt=""
                    className="h-full w-full object-cover opacity-70
                    hover:opacity-80 hover:scale-110 transition duration-500"
                  />
                ) : (
                  <video
                    src={story.fileUrl}
                    className="h-full w-full object-cover opacity-70
                    hover:opacity-80 hover:scale-110 transition duration-500"
                    muted
                  />
                )}
              </div>
            )}

            {/* User avatar */}
            {story.userAvatar ? (
              <img
                src={story.userAvatar}
                alt={story.username}
                className="absolute size-8 top-3 left-3 z-10 rounded-full
                ring ring-gray-100 shadow object-cover"
              />
            ) : (
              <div className="absolute size-8 top-3 left-3 z-10 rounded-full
                ring ring-gray-100 shadow bg-indigo-500 flex items-center justify-center text-white text-xs font-semibold">
                {(story.username || 'U').charAt(0).toUpperCase()}
              </div>
            )}

            {/* Username */}
            <p className="absolute top-12 left-3 text-white text-xs truncate max-w-24 z-10 font-medium shadow-sm">
              {story.username || 'User'}
            </p>

            {/* Time */}
            <p className="absolute bottom-1 right-2 text-xs text-white z-10 font-medium shadow-sm">
              {moment(story.createdAt).fromNow()}
            </p>
          </div>
        ))}
      </div>

      {/* Create Story Modal */}
      {showModal && (
        <StoryModal
          setShowModal={setShowModal}
          fetchStories={fetchStories}
        />
      )}

      {/* View Story Modal */}
      {viewStory && (
        <StoryViewer
          viewStory={viewStory}
          setViewStory={setViewStory}
        />
      )}
    </div>
  );
};

export default StoriesBar;
