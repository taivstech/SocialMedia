import React, { useEffect, useState } from 'react'
import { Pencil, X } from 'lucide-react';
import { useDispatch, useSelector } from 'react-redux';
import toast from 'react-hot-toast';
import { fetchMyProfile, updateAvatar, updateCoverPhoto, updateMyProfile, updatePrivacy } from '../../redux/slices/userSlice';

const ProfileModal = ({ setShowEdit }) => {
  const dispatch = useDispatch();
  const { myProfile, isLoading } = useSelector((s) => s.users);

  const [editForm, setEditForm] = useState({
    fullName: '',
    bio: '',
    dob: '',
    isPrivate: false,
    avatarFile: null,
    coverFile: null,
  });

  useEffect(() => {
    // ensure myProfile exists
    dispatch(fetchMyProfile());
  }, [dispatch]);

  useEffect(() => {
    if (!myProfile) return;
    setEditForm((prev) => ({
      ...prev,
      fullName: myProfile.fullName || '',
      bio: myProfile.bio || '',
      dob: myProfile.dob || '',
      isPrivate: Boolean(myProfile.isPrivate),
    }));
  }, [myProfile]);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    try {
      // Update text fields
      await dispatch(updateMyProfile({ fullName: editForm.fullName, bio: editForm.bio, dob: editForm.dob || null })).unwrap();

      // Privacy (public/private)
      if (typeof editForm.isPrivate === 'boolean') {
        await dispatch(updatePrivacy(editForm.isPrivate)).unwrap();
      }

      // Upload avatar/cover if selected
      if (editForm.avatarFile) {
        await dispatch(updateAvatar(editForm.avatarFile)).unwrap();
      }
      if (editForm.coverFile) {
        await dispatch(updateCoverPhoto(editForm.coverFile)).unwrap();
      }

      toast.success('Profile updated');
      setShowEdit(false);
    } catch (err) {
      toast.error(err || 'Failed to update profile');
    }
  }

  return (
    <div className='fixed top-0 bottom-0 left-0 right-0 z-110 h-screen overflow-y-scroll bg-black/50'>
        <div className='max-w-2xl sm:py-6 mx-auto'>
            <div className='bg-white rounded-lg shadow p-6'>
                <div className="flex items-center justify-between mb-6">
                  <h1 className='text-2xl font-bold text-gray-900'>Edit Profile</h1>
                  <button
                    type="button"
                    onClick={() => setShowEdit(false)}
                    className="p-2 rounded-lg hover:bg-gray-100"
                    title="Close"
                  >
                    <X className="w-5 h-5 text-gray-600" />
                  </button>
                </div>
                <form className='space-y-4' onSubmit={handleSaveProfile}>
                    {/* Profile Picture */}
                    <div className='flex flex-col items-start gap-3'>
                        <label htmlFor="profile_picture" className='block text-sm font-medium text-gray-700 mb-1'>
                            Profile Picture
                            <input hidden type="file" accept='image/*' id='profile_picture'
                            className='w-full p-3 border border-gray-200 rounded-lg' onChange={(e) => setEditForm({
                                ...editForm, avatarFile: e.target.files?.[0] || null
                            })}/>
                            <div className='group/profile relative'>
                                <img src={editForm.avatarFile ? URL.createObjectURL(editForm.avatarFile) : (myProfile?.profilePicture || 'https://via.placeholder.com/96')}
                                className='w-24 h-24 rounded-full object-cover mt-2' alt="" />

                                <div className='absolute hidden group-hover/profile:flex top-0 left-0 right-0 bottom-0
                                bg-black/20 rounded-full items-center justify-center'>
                                    <Pencil className='w-5 h-5 text-white'/>
                                </div>
                            </div>
                        </label>
                    </div>

                {/* Cover Photo */}
                <div className='flex flex-col items-start gap-3'>
                    <label htmlFor="cover_photo" className='block text-sm font-medium text-gray-700 mb-1'>
                        Cover Photo
                        <input hidden type="file" accept='image/*' id='cover_photo'
                            className='w-full p-3 border border-gray-200 rounded-lg' onChange={(e) => setEditForm({
                                ...editForm, coverFile: e.target.files?.[0] || null
                            })}/>
                            <div className='group/cover relative'>
                                <img src={editForm.coverFile ? URL.createObjectURL(editForm.coverFile) : (myProfile?.coverPhoto || 'https://via.placeholder.com/320x160')} alt="" 
                                className='w-80 h-40 rounded-lg bg-gradient-to-r from-indigo-200 via-purple-200 to-pink-200 object-cover mt-2'/>
                            
                                <div className='absolute hidden group-hover/cover:flex top-0 left-0 right-0 bottom-0 bg-black/20 rounded-lg
                                items-center justifycenter'>
                                    <Pencil className='w-5 h-5 text-white'/>
                                </div>
                            </div>
                    </label>
                </div>
                
                <div>
                    <label className='block text-sm font-medium text-gray-700 mb-1'>
                        Name
                    </label>
                    <input type="text" className='w-full p-3 border border-gray-200 rounded-lg' placeholder='Please enter your fullname'
                    onChange={(e) => setEditForm({...editForm, fullName: e.target.value})} value={editForm.fullName} />
                </div>

                <div>
                    <label className='block text-sm font-medium text-gray-700 mb-1'>
                        Bio
                    </label>
                    <textarea rows={3} type="text" className='w-full p-3 border border-gray-200 rounded-lg' placeholder='Please enter a short bio'
                    onChange={(e) => setEditForm({...editForm, bio:e.target.value})} value={editForm.bio} />
                </div>
                <div>
                    <label className='block text-sm font-medium text-gray-700 mb-1'>
                        Date of birth
                    </label>
                    <input
                      type="date"
                      className='w-full p-3 border border-gray-200 rounded-lg'
                      value={editForm.dob || ''}
                      onChange={(e) => setEditForm({ ...editForm, dob: e.target.value })}
                    />
                </div>

                <div className="flex items-center justify-between border border-gray-200 rounded-lg p-3">
                  <div>
                    <p className="text-sm font-medium text-gray-900">Private account</p>
                    <p className="text-xs text-gray-500">Only followers can see your posts (Instagram-like)</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => setEditForm((p) => ({ ...p, isPrivate: !p.isPrivate }))}
                    className={`w-12 h-7 rounded-full transition relative ${editForm.isPrivate ? 'bg-indigo-600' : 'bg-gray-300'}`}
                    aria-label="Toggle private account"
                  >
                    <span
                      className={`absolute top-0.5 w-6 h-6 bg-white rounded-full transition ${editForm.isPrivate ? 'left-5' : 'left-0.5'}`}
                    />
                  </button>
                </div>
                
                <div className='flex justify-end space-x-3 pt-6'>
                    <button onClick={() => setShowEdit(false)} type='button' className='px-4 py-2 border border-gray-300 rounded-lg text-gray-700 hover:bg-gray-50
                    transition-colors cursor-pointer'>Cancel</button>
                    <button disabled={isLoading} type='submit' className='px-4 py-2 bg-gradient-to-r from-indigo-500 to-purple-600 text-white rounded-lg hover:from-indigo-600
                    hover:to-purple-700 transition cursor-pointer'>Save changes</button>
                </div>
                </form>
            </div>
        </div>
    </div>
  )
}

export default ProfileModal