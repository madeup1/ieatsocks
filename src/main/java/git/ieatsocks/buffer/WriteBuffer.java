package git.ieatsocks.buffer;

import git.ieatsocks.operation.Writable;

import java.io.IOException;
import java.nio.channels.WritableByteChannel;

public interface WriteBuffer
{
    void writeByte(byte value);
    void writeShort(short value);
    void writeInt(int value);
    void writeLong(long value);
    void writeFloat(float value);
    void writeDouble(double value);
    void writeVarInt(int value);
    void writeString(final String value);
    <T> void writeWritable(Writable<T> writable, T value);
    int size();
    boolean flush(WritableByteChannel channel) throws IOException;

    default int sizeOfVarInt(int value)
    {
        if ((value & 0xFFFFFF80) == 0) return 1;
        else if ((value & 0xFFFFC000) == 0) return 2;
        else if ((value & 0xFFE00000) == 0) return 3;
        else if ((value & 0xF0000000) == 0) return 4;
        else return 5;
    }
}
