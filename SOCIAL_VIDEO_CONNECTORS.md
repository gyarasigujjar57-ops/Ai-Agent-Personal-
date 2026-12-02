# Video generation and social publishing connectors

## AI video generation
The Android app now has a ComfyUI HTTP connector. It submits an exported ComfyUI API workflow to a user-managed ComfyUI server, waits for completion, and downloads the first generated MP4/WebM/MOV/GIF output into app cache.

This is a real server connector, not a bundled on-device video model. A compatible ComfyUI server, workflow JSON, video-generation nodes, model weights, and GPU/compute are still required. No AI provider key is embedded in the APK. Keep the server private or protected; do not expose an unauthenticated ComfyUI endpoint to the public internet.

## YouTube
The official YouTube Data API resumable uploader is implemented. It uploads a selected video with title, description, tags and privacy status. The default metadata privacy status is `private`. It requires a user-authorized OAuth access token with `youtube.upload` scope and an enabled YouTube Data API project. Tokens are injected at runtime and are not hard-coded or committed. The calling UI must show the exact video and metadata and pass `userApproved=true` only after the user confirms.

Official docs: https://developers.google.com/youtube/data/reference/rest/v3/videos/insert and https://developers.google.com/youtube/data/guides/authentication

## Instagram Reels
The official Graph API Reels publishing client is implemented as a two-step container/publish flow. It requires an Instagram Professional (Creator or Business) account, Meta app permissions, an authorized access token, and a publicly reachable HTTPS video URL. Regular personal/consumer accounts are not supported by this API. The calling UI must show the exact Reel and caption and pass `userApproved=true` only after the user confirms.

Official Meta API collection: https://www.postman.com/meta/instagram/documentation/6yqw8pt/instagram-api

## Not yet completed
- OAuth consent and secure token lifecycle UI/backend for Google and Meta.
- Cloud media hosting for Instagram video URLs.
- A ComfyUI workflow picker/editor and server connection UI.
- Video editing/rendering presets, caption burn-in, audio mixing and thumbnail generation.
- Trend discovery. YouTube public-data search requires API access/quota; Instagram does not expose a general public endpoint for arbitrary trending Reels. Trend selection must use permitted public signals and should not be represented as guaranteed virality.
- End-to-end testing against real authorized accounts and a running GPU server.
