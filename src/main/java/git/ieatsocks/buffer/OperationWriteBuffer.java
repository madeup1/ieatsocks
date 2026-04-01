package git.ieatsocks.buffer;

import git.ieatsocks.operation.LazyWrite;
import git.ieatsocks.operation.PendingWrite;
import git.ieatsocks.operation.Writable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.function.Consumer;

public class OperationWriteBuffer implements DirectWriteBuffer
{
    private final ArrayDeque<PendingWrite> pendingWrites = new ArrayDeque<>();
    private final ByteBuffer buffer;
    private final int bufferSize;
    private int size;

    public OperationWriteBuffer(ByteBuffer writeBuffer)
    {
        this.buffer = writeBuffer;
        this.bufferSize = writeBuffer.capacity();
        this.size = 0;
    }

    /*
        Write a large amount of elements.

        do not mix channel write and buffer writes.
     */
    public void batch(int expectedSize, Consumer<WriteBuffer> consumer)
    {
        ensureWrite(false, expectedSize, (position, channel, source) -> {
            consumer.accept(this);

            return expectedSize;
        });
    }

    private void ensureWriteBefore(boolean direct, int size, LazyWrite write)
    {
        ensureWrite(direct, size, write, pendingWrites::offerFirst);
    }

    private void ensureWrite(boolean direct, int size, LazyWrite write)
    {
        ensureWrite(direct, size, write, pendingWrites::offer);
    }

    private void ensureWrite(boolean direct, int size, LazyWrite write, Consumer<PendingWrite> consumer)
    {
        this.size += size;

        consumer.accept(new PendingWrite(write, size, direct));
    }

    @Override
    public boolean flush(WritableByteChannel channel) throws IOException
    {
        while (!pendingWrites.isEmpty())
        {
            PendingWrite write = pendingWrites.element();

            if (write.isDirect())
            {
                if (buffer.position() > 0 && send(channel) > 0)
                    return false;

                int remaining = write.remaining();

                if (!write.write(channel, buffer))
                {
                    size -= (remaining - write.remaining());
                    return false;
                }

                size -= remaining;
            }
            else
            {
                if (write.remaining() > buffer.remaining() && bufferSize - send(channel) < write.remaining())
                    return false;

                size -= write.remaining();
                write.write(channel, buffer);
            }

            pendingWrites.poll();
        }

        return true;
    }

    private int send(WritableByteChannel channel) throws IOException
    {
        buffer.flip();

        channel.write(buffer);

        if (buffer.hasRemaining())
        {
            int remaining = buffer.remaining();
            buffer.compact();

            return remaining;
        }
        else
        {
            buffer.clear();

            return 0;
        }
    }

    @Override
    public void write(byte[] data)
    {
        if (data.length >= 1024)
        {
            final ByteBuffer buf = ByteBuffer.wrap(data);
            ensureWrite(true, data.length, (position, channel, source) -> {
                return channel.write(buf);
            });
        }
        else
        {
            ensureWrite(false, data.length, (position, channel, source) -> {
                source.put(data);

                return data.length;
            });
        }
    }

    public void writeIntBefore(final int value)
    {
        ensureWriteBefore(false, 4, (position, channel, source) -> {
            source.putInt(value);

            return 4;
        });
    }

    @Override
    public void writeByte(byte value)
    {
        ensureWrite(false, 1, (position, channel, source) -> {
            source.put(value);

            return 1;
        });
    }

    @Override
    public void writeShort(short value)
    {
        ensureWrite(false, 2, (position, channel, source) -> {
            source.putShort(value);

            return 2;
        });
    }

    public void writeInt(final int value)
    {
        ensureWrite(false, 4, (position, channel, source) -> {
            source.putInt(value);

            return 4;
        });
    }

    @Override
    public void writeLong(long value)
    {
        ensureWrite(false, 8, (position, channel, source) -> {
            source.putLong(value);

            return 8;
        });
    }

    @Override
    public void writeFloat(float value)
    {
        ensureWrite(false, 4, (position, channel, source) -> {
            source.putFloat(value);

            return 4;
        });
    }

    @Override
    public void writeDouble(double value)
    {
        ensureWrite(false, 8, (position, channel, source) -> {
            source.putDouble(value);

            return 8;
        });
    }

    @Override
    public void writeVarInt(int value)
    {
        final int size = sizeOfVarInt(value);
        ensureWrite(false, size, (position, channel, source) -> {
            int v = value;
            while ((v & 0xFFFFFF80) != 0) {
                source.put((byte) ((v & 0x7F) | 0x80));
                v >>>= 7;
            }
            source.put((byte) v);
            return size;
        });
    }

    @Override
    public void writeString(String value)
    {
        final byte[] data = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(data.length);
        write(data);
    }

    @Override
    public <T> void writeWritable(Writable<T> writable, T value)
    {
        writable.write(this, value);
    }

    public int size()
    {
        return size;
    }
}
