package git.ieatsocks.operation;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.WritableByteChannel;

public interface LazyWrite
{
    int tryWrite(int position, WritableByteChannel channel, ByteBuffer source) throws IOException;
}
