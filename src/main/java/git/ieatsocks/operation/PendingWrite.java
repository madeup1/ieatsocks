package git.ieatsocks.operation;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.WritableByteChannel;

public class PendingWrite
{
    private final LazyWrite lazyWrite;
    private final int size;
    private final boolean direct;
    private int remaining;

    public PendingWrite(LazyWrite lazyWrite, final int size, boolean direct)
    {
        this.lazyWrite = lazyWrite;
        this.size = size;
        this.direct = direct;
        this.remaining = size;
    }

    public boolean write(WritableByteChannel channel, ByteBuffer source) throws IOException
    {
        remaining -= lazyWrite.tryWrite(source.position(), channel, source);

        return remaining <= 0;
    }

    public int remaining()
    {
        return remaining;
    }

    public boolean isDirect()
    {
        return direct;
    }
}
