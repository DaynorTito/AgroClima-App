import { createHash } from 'node:crypto';

const sign = (params, apiSecret) => {
  const payload = Object.keys(params)
    .sort()
    .map((key) => `${key}=${params[key]}`)
    .join('&');
  return createHash('sha1').update(`${payload}${apiSecret}`).digest('hex');
};

export const createCloudinaryPhotoStorage = ({ cloudName, apiKey, apiSecret, folder, timeoutMs }) => {
  const post = async (action, params, file) => {
    const signedParams = { ...params, timestamp: Math.floor(Date.now() / 1000) };

    const form = new FormData();
    for (const [key, value] of Object.entries(signedParams)) {
      form.append(key, String(value));
    }
    form.append('api_key', apiKey);
    form.append('signature', sign(signedParams, apiSecret));
    if (file) {
      form.append('file', new Blob([file.buffer], { type: file.mimeType }), file.fileName);
    }

    const response = await fetch(`https://api.cloudinary.com/v1_1/${cloudName}/image/${action}`, {
      method: 'POST',
      body: form,
      signal: AbortSignal.timeout(timeoutMs),
    });
    if (!response.ok) {
      throw new Error(`Cloudinary responded with status ${response.status}`);
    }
    return response.json();
  };

  return {
    async upload(file) {
      const result = await post('upload', { folder }, file);
      return { url: result.secure_url, publicId: result.public_id };
    },

    async remove(publicId) {
      await post('destroy', { public_id: publicId });
    },
  };
};
