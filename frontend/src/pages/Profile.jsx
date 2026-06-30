import React, { useEffect } from "react";
import { Link, useParams } from "react-router-dom";
import { useDispatch, useSelector } from "react-redux";
import { useAuth } from "../context/AuthContext";
import { fetchMyProfile, fetchProfile } from "../redux/slices/userSlice";
import { postAPI } from "../api/api";
import Loading from "../components/ui/Loading";
import UserProfileInfo from "../components/ui/UserProfileInfo";
import PostCard from "../components/ui/PostCard";
import moment from "moment";
import ProfileModal from "../components/ui/ProfileModal";

const Profile = () => {
  const { profileId } = useParams();
  const dispatch = useDispatch();
  const { user: currentUser } = useAuth();
  const { profiles } = useSelector((state) => state.users);
  
  const [posts, setPosts] = React.useState([]);
  const [activeTab, setActiveTab] = React.useState("posts");
  const [showEdit, setShowEdit] = React.useState(false);
  const [loading, setLoading] = React.useState(true);

  // Determine which user to show (current user or profile page)
  const userId = profileId || currentUser?.id;
  const user = profiles[userId] || (userId === currentUser?.id ? currentUser : null);
  const isOwnProfile = userId === currentUser?.id;

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        // Ensure we have profile data in store
        let loadedProfile = null;
        if (userId) {
          if (userId === currentUser?.id) {
            loadedProfile = await dispatch(fetchMyProfile()).unwrap();
          } else {
            loadedProfile = await dispatch(fetchProfile(userId)).unwrap();
          }
        }

        // Fetch user posts only if allowed by profile privacy
        const canView = userId === currentUser?.id || Boolean(loadedProfile?.canViewContent);

        if (userId && canView) {
          // Backend PostService paging for /posts/users/{userId} is effectively 1-based
          const response = await postAPI.getUserPosts(userId, 1, 20);
          // Backend PageResponse: { current_page, page_size, total_pages, total_elements, data }
          setPosts(response.data.result.data || []);
        } else {
          setPosts([]);
        }
      } catch (error) {
        console.error('Failed to fetch profile:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [userId, currentUser?.id, dispatch]);

  if (loading) {
    return <Loading />;
  }

  if (!user) {
    return (
      <div className="h-full flex items-center justify-center">
        <p className="text-gray-500">User not found</p>
      </div>
    );
  }

  return (
    <div className="relative h-full overflow-y-scroll bg-gray-50 p-6">
      <div className="max-w-3xl mx-auto">
        {/* Profile Card */}
        <div className="bg-white rounded-2xl shadow overflow-hidden">
          {/* Cover Photo */}
          <div className="h-40 md:h-56 bg-gradient-to-r from-indigo-200 via-purple-200 to-pink-200">
            {user.coverPhoto && !String(user.coverPhoto).includes('stub-url.com') && (
              <img
                src={user.coverPhoto}
                alt=""
                className="w-full h-full object-cover"
                onError={(e) => {
                  e.currentTarget.style.display = 'none';
                }}
              />
            )}
          </div>
          {/* Profile Info */}
          <UserProfileInfo
            user={user}
            posts={posts}
            isOwnProfile={isOwnProfile}
            setShowEdit={setShowEdit}
          />
        </div>

        {/* Tabs */}
        <div className="mt-6">
          <div className="bg-white rounded-xl shadow p-1 flex max-w-md mx-auto">
            {["posts", "media", "likes"].map((tab) => (
              <button
                onClick={() => setActiveTab(tab)}
                key={tab}
                className={`flex-1 px-4 py-2 text-sm font-medium rounded-lg transition-colors cursor-pointer
              ${activeTab === tab ? "bg-indigo-600 text-white" : "text-gray-600 hover:text-gray-900"}`}
              >
                {tab.charAt(0).toUpperCase() + tab.slice(1)}
              </button>
            ))}
          </div>

          {/* Posts */}
          {activeTab === "posts" && (
            <div className="mt-6 flex flex-col items-center gap-6">
              {!isOwnProfile && user.isPrivate && !user.canViewContent ? (
                <div className="bg-white rounded-lg p-10 text-center w-full border border-gray-200">
                  <p className="text-lg font-semibold text-gray-900">This Account is Private</p>
                  <p className="text-sm text-gray-500 mt-2">Follow to see their photos, videos, and likes.</p>
                </div>
              ) : posts.length === 0 ? (
                <div className="bg-white rounded-lg p-8 text-center w-full">
                  <p className="text-gray-500">No posts yet</p>
                </div>
              ) : (
                posts.map((post) => (
                  <PostCard key={post.id} post={post} />
                ))
              )}
            </div>
          )}

          {/* Media */}
          {activeTab === "media" && (
            <div className="grid grid-cols-2 md:grid-cols-3 gap-3 mt-6">
              {!isOwnProfile && user.isPrivate && !user.canViewContent ? (
                <div className="col-span-full bg-white rounded-lg p-10 text-center border border-gray-200">
                  <p className="text-lg font-semibold text-gray-900">This Account is Private</p>
                  <p className="text-sm text-gray-500 mt-2">Follow to see their media.</p>
                </div>
              ) : (
                <>
                  {posts
                    .filter((post) => (post.image_urls?.length || post.imageUrls?.length || post.video_urls?.length || post.videoUrls?.length))
                    .flatMap((post) =>
                      [
                        ...(post.image_urls || post.imageUrls || []).map((url, index) => ({ kind: 'image', url, index })),
                        ...(post.video_urls || post.videoUrls || []).map((url, index) => ({ kind: 'video', url, index })),
                      ].map((file) => (
                        <Link
                          key={`${post.id}-${file.kind}-${file.index}`}
                          to={file.url}
                          target="_blank"
                          className="relative group aspect-square"
                        >
                          {file.kind === 'video' ? (
                            <video
                              src={file.url}
                              className="w-full h-full object-cover rounded-lg"
                              muted
                            />
                          ) : (
                            <img
                              src={file.url}
                              className="w-full h-full object-cover rounded-lg"
                              alt=""
                            />
                          )}
                          <div
                            className="absolute inset-0 bg-black/0 group-hover:bg-black/30 transition-all duration-300
                            flex items-center justify-center"
                          >
                            <p className="text-xs text-white opacity-0 group-hover:opacity-100 transition-opacity">
                              Posted {moment(post.created_at || post.createdAt).fromNow()}
                            </p>
                          </div>
                        </Link>
                      ))
                    )}
                  {posts.filter((post) => (post.image_urls?.length || post.imageUrls?.length || post.video_urls?.length || post.videoUrls?.length)).length === 0 && (
                    <div className="col-span-full text-center text-gray-500 py-12">
                      No media posts yet
                    </div>
                  )}
                </>
              )}
            </div>
          )}

          {/* Likes Tab */}
          {activeTab === "likes" && (
            <div className="mt-6 text-center text-gray-500 py-12">
              Liked posts feature coming soon
            </div>
          )}
        </div>
      </div>
      {/* Edit profile modal */}
      {showEdit && <ProfileModal setShowEdit={setShowEdit}/>}
    </div>
  );
};

export default Profile;
