package id.neotica.imageloader;

import android.view.View;
import android.widget.ImageView;

import id.neotica.imageloader.network.CancelCheck;

final class ImageRequest implements CancelCheck {

    private final String uri;
    private final ImageSize targetSize;
    private final ImageView view;
    private final ImageLoadingListener listener;
    private volatile boolean cancelled;

    ImageRequest(String uri, ImageSize targetSize, ImageView view, ImageLoadingListener listener) {
        this.uri = uri;
        this.targetSize = targetSize;
        this.view = view;
        this.listener = listener;
    }

    String getUri() {
        return uri;
    }

    ImageSize getTargetSize() {
        return targetSize;
    }

    ImageView getView() {
        return view;
    }

    ImageLoadingListener getListener() {
        return listener;
    }

    void cancel() {
        cancelled = true;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
